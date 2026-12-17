package org.mynocounts.audit

import java.util.Locale

/** Narrow IPv4 UDP DNS parser. No TLS inspection, no general packet forwarding. */
object DnsWire {
    const val FIXTURE_DOMAIN = "tracker.audit-demo.test"
    fun u16(b: ByteArray, i: Int) = ((b[i].toInt() and 255) shl 8) or (b[i+1].toInt() and 255)
    fun put(b: ByteArray, i: Int, v: Int) { b[i]=(v shr 8).toByte(); b[i+1]=v.toByte() }
    data class Query(val name: String, val dns: ByteArray, val ip: ByteArray)
    fun parse(packet: ByteArray, n: Int): Query? {
        if(n < 40 || n > packet.size || (packet[0].toInt() and 240)!=64) return null
        val h=(packet[0].toInt() and 15)*4
        if(h<20 || n<h+20 || packet[9].toInt()!=17 || (u16(packet,6) and 0x3fff)!=0) return null
        if(u16(packet,h+2)!=53 || !packet.copyOfRange(16,20).contentEquals(byteArrayOf(10,77,0,2))) return null
        val end=h+u16(packet,h+4)
        if(end>n || end>u16(packet,2) || end<h+20) return null
        val dns=packet.copyOfRange(h+8,end)
        if((dns[2].toInt() and 128)!=0 || u16(dns,4)!=1) return null
        var p=12
        val parts=mutableListOf<String>()
        while(p<dns.size) {
            val len=dns[p++].toInt() and 255
            if(len==0) {
                if(p+4>dns.size || parts.isEmpty()) return null
                return Query(parts.joinToString(".").lowercase(Locale.ROOT),dns,packet.copyOfRange(0,end))
            }
            if(len>63 || p+len>dns.size || p+len>255) return null
            val label=String(dns,p,len,Charsets.US_ASCII)
            if(!label.matches(Regex("[A-Za-z0-9_-]+"))) return null
            parts.add(label); p+=len
        }
        return null
    }
    fun synthetic(name:String) = name==FIXTURE_DOMAIN || name.endsWith("."+FIXTURE_DOMAIN)
    fun fixture(name:String) = name=="audit-demo.test" || name.endsWith(".audit-demo.test")
    fun error(dns:ByteArray, code:Int):ByteArray {
        // Keep only the question; no additional records or payload.
        var p=12
        while(p<dns.size && dns[p].toInt()!=0) p+=1+(dns[p].toInt() and 255)
        val out=dns.copyOf(minOf(p+5,dns.size))
        out[2]=0x81.toByte(); out[3]=(0x80 or code).toByte()
        for(i in 6..11) out[i]=0
        return out
    }
    fun reply(q:Query, dns:ByteArray):ByteArray {
        val h=(q.ip[0].toInt() and 15)*4
        val out=ByteArray(28+dns.size)
        out[0]=0x45; out[8]=64; out[9]=17
        put(out,2,out.size)
        q.ip.copyInto(out,12,16,20); q.ip.copyInto(out,16,12,16)
        put(out,20,53); put(out,22,u16(q.ip,h)); put(out,24,dns.size+8)
        dns.copyInto(out,28)
        var sum=0
        for(i in 0 until 20 step 2) sum+=u16(out,i)
        while(sum>65535) sum=(sum and 65535)+(sum shr 16)
        put(out,10,sum.inv() and 65535)
        return out
    }
}
