package com.badgerific.jarvisainext
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.badgerific.jarvisainext.commands.OfflineCommandRouter
class MainActivity: AppCompatActivity(){ override fun onCreate(savedInstanceState:Bundle?){ super.onCreate(savedInstanceState)
 val l=LinearLayout(this).apply{orientation=1;setPadding(28,40,28,28)}
 val t=TextView(this).apply{text="JARVISAI Next — offline-first assistant";textSize=22f}
 val s=TextView(this).apply{text="Ready. Built-in commands need no network."}
 val b=Button(this).apply{text="Test command: home";setOnClickListener{s.text="Parsed command: "+(OfflineCommandRouter().parse("home")?.id ?: "unknown")}}
 l.addView(t);l.addView(s);l.addView(b);setContentView(l)
}}
