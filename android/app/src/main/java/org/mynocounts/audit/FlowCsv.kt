package org.mynocounts.audit

import java.io.Reader
import java.net.InetAddress
import java.util.Locale

/** Strict connection CSV importer. Only endpoint and counters are returned; no payload, app labels or Info. */
object FlowCsv {
    data class Endpoint(val ip:String,val port:Int,val transport:Int,val protocol:String)
    data class Counts(var flows:Long=0,var sent:Long=0,var received:Long=0)
    data class Summary(val endpoints:Map<Endpoint,Counts>,val rows:Int,val otherRows:Int,val first:String?,val last:String?)
    private val header="IPProto,SrcIP,SrcPort,DstIp,DstPort,UID,App,PackageName,Proto,Status,Info,BytesSent,BytesRcvd,PktsSent,PktsRcvd,FirstSeen,LastSeen".split(",")
    // PCAPdroid currently writes plain comma-separated fields; fail closed on ambiguous extra commas.
    fun parse(reader:Reader,pkg:String):Summary {
        require(pkg.isNotBlank()){"Missing package"}
        val lines=reader.buffered()
        val h=boundedLine(lines)?.removePrefix("\uFEFF")?.split(",") ?: error("Empty CSV")
        require(h==header || h==header+listOf("Malicious")){"Unsupported connection CSV header"}
        var rows=0;var other=0;var total=0
        val endpoints=linkedMapOf<Endpoint,Counts>()
        var first:String?=null;var last:String?=null
        while(true){
            val line=boundedLine(lines) ?: break
            if(line.isBlank())continue
            require(++total<=20000){"CSV exceeds 20,000 connections"}
            val a=line.split(",")
            require(a.size==h.size){"Ambiguous CSV row; export without commas in connection fields"}
            if(a[7]!=pkg){other++;continue}
            val proto=a[0].toIntOrNull() ?: error("Invalid IP protocol")
            require(proto in 0..255){"Invalid IP protocol"}
            val ip=canonicalIp(a[3])
            val port=a[4].toIntOrNull() ?: error("Invalid destination port")
            require(port in 0..65535){"Invalid destination port"}
            val appProto=a[8].takeIf{it.length in 1..32 && it.matches(Regex("[A-Za-z0-9_.+/-]+"))} ?: "Unknown"
            val sent=counter(a[11]);val received=counter(a[12])
            counter(a[13]);counter(a[14])
            val start=a[15].takeIf{it.length in 1..48 && it.matches(Regex("[0-9TtZz:.+ -]+"))}
            val end=a[16].takeIf{it.length in 1..48 && it.matches(Regex("[0-9TtZz:.+ -]+"))}
            // Raw timestamp strings are not used for duration/compliance. Preserve no source IP or info.
            if(start!=null && (first==null || start<first))first=start
            if(end!=null && (last==null || end>last))last=end
            val key=Endpoint(ip,port,proto,appProto.uppercase(Locale.ROOT))
            val c=endpoints.getOrPut(key){require(endpoints.size<2000){"Too many distinct endpoints"};Counts()}
            c.flows=Math.addExact(c.flows,1L);c.sent=Math.addExact(c.sent,sent);c.received=Math.addExact(c.received,received)
            rows++
        }
        return Summary(endpoints,rows,other,first,last)
    }
    private fun boundedLine(reader:Reader):String?{
        val b=StringBuilder()
        while(true){
            val c=reader.read()
            if(c<0)return if(b.isEmpty())null else b.toString()
            if(c==10)return b.toString().removeSuffix("\r")
            require(b.length<16384){"CSV line too large"}
            b.append(c.toChar())
        }
    }
    private fun counter(s:String):Long=s.toLongOrNull()?.takeIf{it in 0..1_000_000_000_000_000L} ?: error("Invalid byte or packet count")
    private fun canonicalIp(s:String):String{
        // Only numeric literals, never perform a DNS lookup.
        require(s.length in 1..45 && s.matches(Regex("[0-9A-Fa-f:.]+"))){"Non-numeric destination IP"}
        if(!s.contains(":")){
            val p=s.split(".")
            require(p.size==4 && p.all{it.matches(Regex("[0-9]{1,3}")) && (it.toIntOrNull() ?: 256) in 0..255}){"Invalid IPv4"}
            return p.joinToString("."){it.toInt().toString()}
        }
        return InetAddress.getByName(s).hostAddress ?: error("Invalid IPv6")
    }
}
