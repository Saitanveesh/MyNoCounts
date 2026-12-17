package org.mynocounts.audit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object FlowStore{
    private fun prefs(c:Context)=c.getSharedPreferences("connection_imports",Context.MODE_PRIVATE)
    @Synchronized fun all(c:Context)=JSONArray(prefs(c).getString("sessions","[]") ?: "[]")
    @Synchronized fun clear(c:Context){prefs(c).edit().remove("sessions").commit()}
    @Synchronized fun add(c:Context,pkg:String,state:String,scene:String,s:FlowCsv.Summary){
        val a=all(c)
        require(a.length()<40){"Maximum 40 imports; export and delete older records"}
        val e=JSONArray()
        for((k,v) in s.endpoints)e.put(JSONObject().put("ip",k.ip).put("port",k.port).put("transport",k.transport).put("protocol",k.protocol).put("flows",v.flows).put("sent",v.sent).put("received",v.received))
        a.put(JSONObject().put("source","User-authorized PCAPdroid connection CSV; coverage unverified").put("app",pkg).put("state",state).put("scenario",scene).put("imported",System.currentTimeMillis()).put("rows",s.rows).put("otherRowsIgnored",s.otherRows).put("firstSeenText",s.first).put("lastSeenText",s.last).put("endpoints",e))
        check(prefs(c).edit().putString("sessions",a.toString()).commit()){"Storage write failed"}
    }
    fun findings(c:Context,pkg:String?):String{
        val all=all(c);val sessions=(0 until all.length()).map{all.getJSONObject(it)}.filter{it.optString("app")==pkg}
        val sb=StringBuilder("IMPORTED CONNECTION EVIDENCE\n")
        if(sessions.isEmpty())return sb.append("No imported connection captures.").toString()
        fun endpoints(s:JSONObject):Map<String,JSONObject>{
            val a=s.getJSONArray("endpoints");return (0 until a.length()).map{a.getJSONObject(it)}.associateBy{it.getString("ip")+" | "+it.getInt("port")+" | IP "+it.getInt("transport")+" | "+it.getString("protocol")}
        }
        for(s in sessions.takeLast(6)){
            val e=endpoints(s);sb.append(s.optString("state")+" — "+s.optString("scenario")+"\n")
            sb.append(s.optInt("rows").toString()+" connection rows; "+e.size+" endpoints; "+s.optInt("otherRowsIgnored")+" other-app rows ignored\n")
            sb.append("Sent / received: "+e.values.sumOf{it.optLong("sent")}+" / "+e.values.sumOf{it.optLong("received")}+" bytes\n")
        }
        val r=sessions.lastOrNull{it.optString("state")=="Rejected tracking"}
        val a=sessions.lastOrNull{it.optString("state")=="Accepted tracking"&&it.optString("scenario")==r?.optString("scenario")}
        if(r==null||a==null||r.optInt("rows")==0||a.optInt("rows")==0)return sb.append("Insufficient imported evidence for comparison. Empty imports do not prove absence.").toString()
        val re=endpoints(r);val ae=endpoints(a);val keys=re.keys+ae.keys
        sb.append("\nPaired endpoint counts (rejected / accepted):\n")
        for(key in keys.sorted().take(100))sb.append(key+": "+(re[key]?.optLong("flows")?:0)+" / "+(ae[key]?.optLong("flows")?:0)+"\n")
        if(keys.size>100)sb.append("Showing 100 endpoints; export contains all.\n")
        sb.append("Observed in both: "+re.keys.intersect(ae.keys).size+"; rejected only: "+(re.keys-ae.keys).size+"; accepted only: "+(ae.keys-re.keys).size+"\n")
        return sb.append("Imported metadata, not live integrated forwarding. Attribution depends on capture export. Time windows, network conditions and completeness are not independently verified. Endpoint differences do not prove tracking or consent violations.").toString()
    }
}
