package org.mynocounts.fixture

import android.app.Activity
import android.os.Bundle
import android.widget.*
import java.net.*
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.SecureRandom

class FixtureActivity:Activity(){
    private lateinit var log:TextView
    private lateinit var inconsistent:Switch
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        val l=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,48,32,32)}
        fun text(s:String)=TextView(this).apply{text=s;textSize=18f;setPadding(0,16,0,16)}
        l.addView(text("Consent Lab — controlled fixture"))
        l.addView(text("We request consent for optional advertising and tracking. No personal data is collected. Choose a test behaviour, then accept or reject."))
        inconsistent=Switch(this).apply{text="Continue synthetic tracker after rejection"};l.addView(inconsistent)
        for(state in listOf("Accept tracking","Reject tracking")){
            l.addView(Button(this).apply{text=state;setOnClickListener{runTest(state.startsWith("Accept"))}})
        }
        log=text("No requests sent.");l.addView(log);setContentView(l)
    }
    private fun runTest(accept:Boolean){
        val track=accept||inconsistent.isChecked
        log.text="Running synthetic DNS requests..."
        Thread{
            val service=send("service.audit-demo.test")
            val tracker=if(track)send("tracker.audit-demo.test") else "Not sent"
            runOnUiThread{log.text="Ground truth\nConsent: "+(if(accept)"Accepted" else "Rejected")+"\nService: "+service+"\nSynthetic tracker: "+tracker+"\nNo external endpoint or personal data."}
        }.start()
    }
    private fun send(name:String):String{
        return try{
            val cm=getSystemService(android.net.ConnectivityManager::class.java)
            val net=cm.activeNetwork
            val caps=net?.let{cm.getNetworkCapabilities(it)}
            val links=net?.let{cm.getLinkProperties(it)}
            if(caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)!=true || links?.dnsServers?.none{it.hostAddress=="10.77.0.2"}!=false) return "Not sent; start MyNoCounts scoped VPN first"
            val bytes=ByteArrayOutputStream(); val d=DataOutputStream(bytes); val id=SecureRandom().nextInt(65536)
            d.writeShort(id);d.writeShort(0x100);d.writeShort(1);d.writeShort(0);d.writeShort(0);d.writeShort(0)
            for(label in name.split(".")){d.writeByte(label.length);d.write(label.toByteArray(Charsets.US_ASCII))}
            d.writeByte(0);d.writeShort(1);d.writeShort(1)
            DatagramSocket().use{s->
                net!!.bindSocket(s);s.soTimeout=2000;s.connect(InetAddress.getByName("10.77.0.2"),53)
                val q=bytes.toByteArray();s.send(DatagramPacket(q,q.size))
                val buf=ByteArray(512);val p=DatagramPacket(buf,buf.size);s.receive(p)
                if(p.length>=12 && ((buf[0].toInt() and 255)*256+(buf[1].toInt() and 255))==id) "Sent; local DNS response received" else "Sent; invalid response"
            }
        }catch(e:Exception){"No response; start scoped audit first ("+e.javaClass.simpleName+")"}
    }
}
