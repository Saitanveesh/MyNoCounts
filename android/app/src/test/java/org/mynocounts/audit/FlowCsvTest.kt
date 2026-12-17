package org.mynocounts.audit
import org.junit.Assert.*
import org.junit.Test
import java.io.StringReader
class FlowCsvTest {
    private val h="IPProto,SrcIP,SrcPort,DstIp,DstPort,UID,App,PackageName,Proto,Status,Info,BytesSent,BytesRcvd,PktsSent,PktsRcvd,FirstSeen,LastSeen"
    private fun row(pkg:String,ip:String="192.0.2.1",proto:Int=6)= "$proto,10.0.0.1,4567,$ip,443,10123,Demo,$pkg,TLS,Closed,private.example/path?token=secret,100,200,1,2,2026-12-17T10:00:00Z,2026-12-17T10:00:01Z"
    @Test fun aggregatesAndFilters(){val s=FlowCsv.parse(StringReader(h+"\n"+row("test.app")+"\n"+row("test.app")+"\n"+row("other.app")),"test.app");assertEquals(2,s.rows);assertEquals(1,s.otherRows);assertEquals(2L,s.endpoints.values.single().flows);assertEquals(200L,s.endpoints.values.single().sent);assertFalse(s.toString().contains("secret"))}
    @Test fun acceptsIpv6Udp(){val s=FlowCsv.parse(StringReader(h+"\n"+row("test.app","2001:db8::1",17)),"test.app");assertEquals(17,s.endpoints.keys.single().transport)}
    @Test(expected=IllegalArgumentException::class) fun rejectsAmbiguousRow(){FlowCsv.parse(StringReader(h+"\n"+row("test.app")+",unexpected"),"test.app")}
    @Test(expected=IllegalArgumentException::class) fun rejectsHostname(){FlowCsv.parse(StringReader(h+"\n"+row("test.app","example.com")),"test.app")}
}
