package org.mynocounts.audit
import org.junit.Test
import org.junit.Assert.*
class DnsWireTest {
    @Test fun parsesAndReplies(){
        val name="tracker.audit-demo.test"
        val d=mutableListOf<Byte>(0,1,1,0,0,1,0,0,0,0,0,0)
        for(l in name.split(".")){d.add(l.length.toByte());d.addAll(l.toByteArray().toList())}
        d.addAll(listOf<Byte>(0,0,1,0,1))
        val p=ByteArray(28+d.size);p[0]=0x45;p[9]=17;p[12]=10;p[15]=1;p[16]=10;p[17]=77;p[19]=2
        DnsWire.put(p,2,p.size);DnsWire.put(p,20,12000);DnsWire.put(p,22,53);DnsWire.put(p,24,8+d.size);d.toByteArray().copyInto(p,28)
        val q=DnsWire.parse(p,p.size)!!
        assertEquals(name,q.name);assertTrue(DnsWire.synthetic(q.name))
        val response=DnsWire.reply(q,DnsWire.error(q.dns,3))
        assertEquals(12000,DnsWire.u16(response,22));assertEquals(3,response[31].toInt() and 15)
        assertNull(DnsWire.parse(p,12));p[9]=6;assertNull(DnsWire.parse(p,p.size))
    }
    @Test fun rejectsSuffixImpersonation(){assertFalse(DnsWire.synthetic("tracker.audit-demo.test.evil.test"))}
}
