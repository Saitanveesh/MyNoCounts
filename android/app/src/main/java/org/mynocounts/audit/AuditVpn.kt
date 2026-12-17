package org.mynocounts.audit

import android.app.*
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.*
import java.util.concurrent.atomic.AtomicBoolean

class AuditVpn: VpnService() {
    companion object { @Volatile var running=false; const val STOP="stop" }
    @Volatile private var tun:ParcelFileDescriptor?=null
    private var worker:Thread?=null
    private val active=AtomicBoolean(false)
    private var session=""
    override fun onStartCommand(intent:Intent?, flags:Int, startId:Int):Int {
        if(intent?.action==STOP){ finish("Stopped"); return START_NOT_STICKY }
        if(active.get()) return START_NOT_STICKY
        val request=intent ?: return START_NOT_STICKY
        session=request.getStringExtra("id") ?: return START_NOT_STICKY
        val pkg=request.getStringExtra("pkg") ?: return START_NOT_STICKY
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("audit","Privacy observation",NotificationManager.IMPORTANCE_LOW))
        val stop=PendingIntent.getService(this,1,Intent(this,AuditVpn::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE)
        val open=PendingIntent.getActivity(this,2,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        startForeground(1,Notification.Builder(this,"audit").setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("MyNoCounts • DNS audit").setContentText("Observing "+pkg).setOngoing(true)
            .setContentIntent(open).addAction(Notification.Action.Builder(null,"Stop",stop).build()).build())
        try {
            val cm=getSystemService(ConnectivityManager::class.java)
            val network=cm.activeNetwork
            val links=network?.let { cm.getLinkProperties(it) }
            val resolver=links?.dnsServers?.firstOrNull { it is Inet4Address || it is Inet6Address }
            val fixtureOnly=pkg=="org.mynocounts.fixture"
            if(!fixtureOnly && (network==null || resolver==null || links?.isPrivateDnsActive==true)){
                finish("Unavailable: no ordinary DNS resolver or Private DNS active"); return START_NOT_STICKY
            }
            tun=Builder().setSession("MyNoCounts DNS observation").setMtu(1500)
                .addAddress("10.77.0.1",32).addDnsServer("10.77.0.2").addRoute("10.77.0.2",32)
                .allowFamily(OsConstants.AF_INET6).addAllowedApplication(pkg).setBlocking(true)
                .establish() ?: throw IllegalStateException("VPN permission or interface unavailable")
            active.set(true); running=true; Store.status(this,session,"Observing")
            val descriptor=tun!!
            val captureId=session
            worker=Thread {
                try {
                    val input=FileInputStream(descriptor.fileDescriptor)
                    val output=FileOutputStream(descriptor.fileDescriptor)
                    val buf=ByteArray(65535)
                    while(active.get() && tun===descriptor){
                        val n=input.read(buf)
                        if(n<0) break
                        val q=DnsWire.parse(buf,n)
                        if(q==null){ Store.error(this,captureId); continue }
                        Store.event(this,captureId,q.name)
                        val response=if(fixtureOnly && DnsWire.fixture(q.name)) DnsWire.error(q.dns,3) else try {
                            if(fixtureOnly || resolver==null || network==null) throw IllegalStateException("No upstream")
                            DatagramSocket().use { s ->
                                check(protect(s)); network.bindSocket(s); s.soTimeout=1500
                                s.connect(resolver,53); s.send(DatagramPacket(q.dns,q.dns.size))
                                val data=ByteArray(1472); val p=DatagramPacket(data,data.size); s.receive(p)
                                check(p.length>=12 && DnsWire.u16(data,0)==DnsWire.u16(q.dns,0))
                                data.copyOf(p.length)
                            }
                        } catch(e:Exception){ Store.error(this,captureId); DnsWire.error(q.dns,2) }
                        if(active.get() && tun===descriptor) output.write(DnsWire.reply(q,response))
                    }
                } catch(e:Exception){ if(active.get() && tun===descriptor) Store.error(this,captureId) }
                finally { if(active.get() && tun===descriptor) android.os.Handler(mainLooper).post{if(tun===descriptor) finish("Capture ended unexpectedly")} }
            }.apply { start() }
            android.os.Handler(mainLooper).postDelayed({ if(active.get() && tun===descriptor) finish("Time limit reached") },120000)
        }catch(e:Exception){finish("Capture failed: "+e.javaClass.simpleName)}
        return START_NOT_STICKY
    }
    private fun finish(reason:String){
        active.set(false); running=false
        try{tun?.close()}catch(_:Exception){}; tun=null
        if(session.isNotEmpty()){Store.status(this,session,reason,true);session=""}
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()
    }
    override fun onRevoke(){finish("VPN permission revoked");super.onRevoke()}
    override fun onDestroy(){if(active.get()) finish("Service destroyed");super.onDestroy()}
}
