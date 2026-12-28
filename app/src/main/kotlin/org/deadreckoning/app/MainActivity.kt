package org.deadreckoning.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import org.deadreckoning.core.BuildSmoke

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = BuildSmoke.MESSAGE })
    }
}
