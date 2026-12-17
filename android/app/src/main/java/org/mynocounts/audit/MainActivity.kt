package org.mynocounts.audit

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.VpnService
import android.os.Bundle
import android.view.View
import android.widget.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class MainActivity:Activity(){
    private lateinit var root:LinearLayout
    private lateinit var picker:Spinner
    private lateinit var choice:Spinner
    private lateinit var scenario:EditText
    private lateinit var confirm:CheckBox
    private lateinit var ocr:TextView
    private lateinit var report:TextView
    private var packages=listOf<String>()
    private var pendingPackage=""
    private var pendingState=""
    private var pendingScenario=""
    private var export=""
    private var flowPackage=""
    private var flowState=""
    private var flowScenario=""
    private val recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun label(s:String,size:Float=16f):TextView=TextView(this).apply{text=s;textSize=size;setTextColor(Color.rgb(27,40,52));setPadding(0,dp(8),0,dp(8))}
    private fun button(s:String,action:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setOnClickListener{action()}}
    override fun onCreate(b:Bundle?){
        super.onCreate(b)
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(22),dp(24),dp(22),dp(24));setBackgroundColor(Color.WHITE)}
        setContentView(ScrollView(this).apply{addView(root)})
        root.setOnApplyWindowInsetsListener { v,insets ->
            if(android.os.Build.VERSION.SDK_INT>=30){val bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(dp(22)+bars.left,dp(24)+bars.top,dp(22)+bars.right,dp(24)+bars.bottom)}
            insets
        }
        root.addView(label("MyNoCounts",32f).apply{setTypeface(null,Typeface.BOLD)})
        root.addView(label("Independent mobile privacy auditing"))
        root.addView(label("01  Select an application",20f))
        val apps=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .filter{it.activityInfo.packageName!=packageName}.distinctBy{it.activityInfo.packageName}.sortedBy{it.loadLabel(packageManager).toString()}
        packages=apps.map{it.activityInfo.packageName}
        picker=Spinner(this);picker.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,apps.map{it.loadLabel(packageManager).toString()+" • "+it.activityInfo.packageName});root.addView(picker)
        root.addView(label("02  Confirm consent",20f))
        root.addView(button("Read consent screenshot (local OCR)"){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),10)})
        ocr=label("No screenshot selected. Manual confirmation is supported.");root.addView(ocr)
        choice=Spinner(this);choice.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Rejected tracking","Accepted tracking","Before decision"));root.addView(choice)
        scenario=EditText(this).apply{hint="Repeatable scenario (e.g. Home screen 30s)";setSingleLine(true)};root.addView(scenario)
        confirm=CheckBox(this).apply{text="I confirm this choice and authorize observation of the selected app."};root.addView(confirm)
        root.addView(label("03  Observe",20f))
        root.addView(label("DNS-only capture: IPv4 UDP queries to the local resolver. No encrypted DNS, full traffic, or payload inspection. Capture can affect DNS; stop if connectivity changes.",14f))
        root.addView(button("Start authorized session"){
            val p=packages.getOrNull(picker.selectedItemPosition)
            if(p==null||!confirm.isChecked||scenario.text.isBlank()||AuditVpn.running){toast("Select an app, enter a scenario, confirm consent, and stop any active session.");return@button}
            pendingPackage=p;pendingState=choice.selectedItem.toString();pendingScenario=scenario.text.toString().trim()
            val i=VpnService.prepare(this);if(i!=null)startActivityForResult(i,11) else startAudit()
        })
        root.addView(button("Open selected app"){packages.getOrNull(picker.selectedItemPosition)?.let{packageManager.getLaunchIntentForPackage(it)?.let{v->startActivity(v)}}})
        root.addView(button("Stop observation"){startService(Intent(this,AuditVpn::class.java).setAction(AuditVpn.STOP));toast("Stopping observation")})
        root.addView(label("04  Connection analysis",20f))
        root.addView(label("Optional: import an authorized PCAPdroid connection CSV for this app and consent state. Stop live DNS capture first. Only connection metadata is retained; no packet payload or URL. Use a fresh, app-filtered capture with the same actions for each state.",14f))
        root.addView(button("Import connection CSV"){
            val p=packages.getOrNull(picker.selectedItemPosition)
            if(p==null||!confirm.isChecked||scenario.text.isBlank()||AuditVpn.running){toast("Stop observation, select app, enter scenario and confirm consent.");return@button}
            flowPackage=p;flowState=choice.selectedItem.toString();flowScenario=scenario.text.toString().trim()
            android.app.AlertDialog.Builder(this).setTitle("Confirm capture source").setMessage("I exported a fresh, unfiltered connection list for the selected app and the confirmed consent state, with no TLS decryption. I understand that completeness cannot be verified.").setNegativeButton("Cancel",null).setPositiveButton("Import"){_,_->startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),13)}.show()
        })
        root.addView(label("05  Findings",20f))
        root.addView(button("Refresh evidence"){refresh()})
        report=label("",14f).apply{setTextIsSelectable(true)};root.addView(report)
        root.addView(button("Export local JSON report"){refresh();export=org.json.JSONObject().put("schema",1).put("captureScope","IPv4 UDP DNS only").put("sessions",Store.all(this)).put("connectionImports",FlowStore.all(this)).put("selectedAppFindings",report.text.toString()).toString(2);startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"mynocounts-audit.json"),12)})
        root.addView(button("Delete all local observations"){if(AuditVpn.running)toast("Stop first") else android.app.AlertDialog.Builder(this).setMessage("Delete all stored audit sessions?").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->Store.clear(this);FlowStore.clear(this);refresh()}.show()})
        picker.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){confirm.isChecked=false;refresh()}
            override fun onNothingSelected(parent:AdapterView<*>?){}
        }
        refresh()
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun startAudit(){
        val id=Store.start(this,pendingPackage,pendingState,pendingScenario,true)
        startForegroundService(Intent(this,AuditVpn::class.java).putExtra("id",id).putExtra("pkg",pendingPackage))
        confirm.isChecked=false;toast("Session started; check notification, then open selected app.");refresh()
    }
    override fun onResume(){super.onResume();if(::report.isInitialized)refresh()}
    override fun onActivityResult(req:Int,result:Int,data:Intent?){
        super.onActivityResult(req,result,data)
        if(result!=RESULT_OK)return
        when(req){
            11->startAudit()
            10->data?.data?.let{uri->try{
                recognizer.process(InputImage.fromFilePath(this,uri)).addOnSuccessListener{r->
                    val lower=r.text.lowercase()
                    val purposes=listOf("advertising","tracking","analytics","personalization","personal data").filter{lower.contains(it)}
                    ocr.text="Detected topics: "+purposes.ifEmpty{listOf("Unclear")}.joinToString()+"\n\n"+r.text.take(1800)+"\nConfirm actual choice manually."
                    confirm.isChecked=false
                }.addOnFailureListener{ocr.text="OCR failed; manual confirmation required."}
            }catch(_:Exception){ocr.text="Unable to read screenshot."}}
            13->data?.data?.let{uri->
                val p=flowPackage;val state=flowState;val scene=flowScenario
                if(p.isBlank()){toast("Import context lost; choose app and consent again.");return}
                Thread {
                    try {
                        val input=contentResolver.openInputStream(uri) ?: error("Cannot open file")
                        val parsed=input.bufferedReader(Charsets.UTF_8).use{FlowCsv.parse(it,p)}
                        FlowStore.add(this,p,state,scene,parsed)
                        runOnUiThread{confirm.isChecked=false;refresh();toast("Connection metadata imported")}
                    }catch(e:Exception){runOnUiThread{toast("Import rejected: "+(e.message ?: "invalid CSV"))}}
                }.start()
            }
            12->data?.data?.let{uri->try{contentResolver.openOutputStream(uri)?.use{it.write(export.toByteArray())};toast("Report exported")}catch(_:Exception){toast("Export failed")}}
        }
    }
    private fun refresh(){
        val a=Store.all(this);val sb=StringBuilder()
        val pkg=packages.getOrNull(picker.selectedItemPosition)
        val sessions=(0 until a.length()).map{a.getJSONObject(it)}.filter{it.optString("app")==pkg}
        if(sessions.isEmpty())sb.append("No observations for selected app.\n")
        val recent=sessions.takeLast(12)
        for(s in recent){
            val e=s.getJSONObject("events")
            sb.append(s.optString("state")+" • "+s.optString("status")+"\n")
            sb.append(s.optString("scenario")+" | "+e.length()+" visible domain groups | "+s.optInt("errors")+" capture errors\n")
            for(k in e.keys())sb.append("  "+k+" — "+e.optInt(k)+" DNS queries\n")
            sb.append("\n")
        }
        val comparable=sessions.filter{it.optLong("end")>0 && it.optString("status") in listOf("Stopped","Time limit reached") && it.optInt("errors")==0}
        val rejected=comparable.lastOrNull{it.optString("state")=="Rejected tracking"}
        val accepted=comparable.lastOrNull{it.optString("state")=="Accepted tracking" && it.optString("scenario")==rejected?.optString("scenario")}
        if(rejected!=null && accepted!=null){
            val r=rejected.getJSONObject("events");val t=accepted.getJSONObject("events")
            val rd=rejected.optLong("end")-rejected.optLong("start");val ad=accepted.optLong("end")-accepted.optLong("start")
            sb.append("COMPARISON (same scenario label; user-confirmed)\n")
            sb.append("Rejected: "+rd/1000+"s | Accepted: "+ad/1000+"s\n")
            if(kotlin.math.abs(rd-ad)>5000)sb.append("Warning: duration differs by more than five seconds. Repeat with matched windows.\n")
            val key=DnsWire.FIXTURE_DOMAIN
            if(pkg=="org.mynocounts.fixture" && r.optInt(key)>0) sb.append("Synthetic tracker query observed after rejection. Possible inconsistency in controlled fixture.\n")
            else if(pkg=="org.mynocounts.fixture")sb.append("Synthetic tracker query not observed after rejection within this window.\n")
            else sb.append("Domain differences only. No verified tracker classification or legal conclusion.\n")
            sb.append("Rejected / accepted DNS query counts:\n")
            for(k in (r.keys().asSequence().toSet()+t.keys().asSequence().toSet()).sorted())sb.append(k+": "+r.optInt(k)+" / "+t.optInt(k)+"\n")
            sb.append("Unequal time windows, caching and DNS coverage limit interpretation.")
        }else sb.append("Insufficient evidence for paired comparison. Complete accepted and rejected sessions with the same scenario and no reported errors.")
        sb.append("\n\n"+FlowStore.findings(this,pkg))
        report.text=sb.toString()
    }
    override fun onDestroy(){recognizer.close();super.onDestroy()}
}
