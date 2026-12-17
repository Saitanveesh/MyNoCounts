package org.mynocounts.audit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Store {
    private fun prefs(c:Context)=c.getSharedPreferences("audit",Context.MODE_PRIVATE)
    @Synchronized fun all(c:Context):JSONArray=JSONArray(prefs(c).getString("sessions","[]") ?: "[]")
    private fun save(c:Context,a:JSONArray) { prefs(c).edit().putString("sessions",a.toString()).commit() }
    @Synchronized fun start(c:Context,pkg:String,state:String,scenario:String,confirmed:Boolean):String {
        val a=all(c); val id=java.util.UUID.randomUUID().toString()
        a.put(JSONObject().put("id",id).put("app",pkg).put("state",state).put("scenario",scenario)
            .put("confirmed",confirmed).put("start",System.currentTimeMillis()).put("end",0L)
            .put("status","Starting").put("mode","IPv4 UDP DNS only").put("events",JSONObject()).put("firstSeen",JSONObject()).put("lastSeen",JSONObject()).put("errors",0))
        save(c,a); return id
    }
    @Synchronized fun modify(c:Context,id:String,fn:(JSONObject)->Unit) {
        val a=all(c)
        for(i in 0 until a.length()) { val s=a.getJSONObject(i); if(s.getString("id")==id) { fn(s); save(c,a); return } }
    }
    fun event(c:Context,id:String,name:String)=modify(c,id) { s ->
        val e=s.getJSONObject("events")
        // A full hostname may contain unique identifiers: only store fixed fixture names or a coarse suffix.
        val parts=name.split(".")
        val key=if(DnsWire.synthetic(name)) DnsWire.FIXTURE_DOMAIN else if(DnsWire.fixture(name)) "service.audit-demo.test" else parts.takeLast(2).joinToString(".")
        if(e.has(key)||e.length()<500) {
            val now=System.currentTimeMillis()
            if(!e.has(key)) s.getJSONObject("firstSeen").put(key,now)
            s.getJSONObject("lastSeen").put(key,now)
            e.put(key,e.optInt(key)+1)
        } else s.put("errors",s.optInt("errors")+1)
    }
    fun error(c:Context,id:String)=modify(c,id){ it.put("errors",it.optInt("errors")+1) }
    fun status(c:Context,id:String,value:String,ended:Boolean=false)=modify(c,id){ it.put("status",value); if(ended) it.put("end",System.currentTimeMillis()) }
    @Synchronized fun clear(c:Context){save(c,JSONArray())}
}
