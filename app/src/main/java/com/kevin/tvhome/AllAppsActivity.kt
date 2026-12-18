package com.kevin.tvhome

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class AllAppsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = packageManager
        val d = resources.displayMetrics.density

        val seen = HashSet<String>()
        val apps = ArrayList<Pair<String, String>>() // package to label
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val i = Intent(Intent.ACTION_MAIN).addCategory(cat)
            for (ri in pm.queryIntentActivities(i, 0)) {
                val p = ri.activityInfo.packageName
                if (p == packageName || !seen.add(p)) continue
                apps.add(p to ri.loadLabel(pm).toString())
            }
        }
        apps.sortBy { it.second.lowercase() }

        val grid = GridView(this)
        grid.numColumns = 6
        grid.stretchMode = GridView.STRETCH_COLUMN_WIDTH
        grid.verticalSpacing = (12 * d).toInt()
        grid.horizontalSpacing = (12 * d).toInt()
        val pad = (36 * d).toInt()
        grid.setPadding(pad, pad, pad, pad)
        grid.clipToPadding = false
        grid.setSelector(R.drawable.bg_grid_sel)
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size
            override fun getItem(position: Int) = apps[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val (pkg, label) = apps[position]
                val box = LinearLayout(this@AllAppsActivity)
                box.orientation = LinearLayout.VERTICAL
                box.gravity = Gravity.CENTER
                box.setPadding((8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt())
                val icon = ImageView(this@AllAppsActivity)
                icon.setImageDrawable(Util.icon(pm, pkg))
                box.addView(icon, LinearLayout.LayoutParams((56 * d).toInt(), (56 * d).toInt()))
                val tv = TextView(this@AllAppsActivity)
                tv.text = label
                tv.setTextColor(Color.WHITE)
                tv.textSize = 12f
                tv.maxLines = 1
                tv.gravity = Gravity.CENTER
                tv.ellipsize = android.text.TextUtils.TruncateAt.END
                box.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = (6 * d).toInt() })
                return box
            }
        }
        grid.setOnItemClickListener { _, _, pos, _ -> Util.launch(this, apps[pos].first) }
        setContentView(grid)
    }
}
