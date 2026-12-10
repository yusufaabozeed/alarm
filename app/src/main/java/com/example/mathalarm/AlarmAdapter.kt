package com.example.mathalarm

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Calendar

class AlarmAdapter(
    private val items: MutableList<AlarmItem>,
    private val onToggle: (AlarmItem, Boolean) -> Unit,
    private val onEdit: (AlarmItem) -> Unit,
    private val onDelete: (AlarmItem) -> Unit,
    private val onTest: (AlarmItem) -> Unit
) : RecyclerView.Adapter<AlarmAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvTime: TextView = v.findViewById(R.id.tvItemTime)
        val tvLabel: TextView = v.findViewById(R.id.tvItemLabel)
        val tvMeta: TextView = v.findViewById(R.id.tvItemMeta)
        val swEnabled: MaterialSwitch = v.findViewById(R.id.switchItemEnabled)
        val btnTest: ImageButton = v.findViewById(R.id.btnItemTest)
        val btnDelete: ImageButton = v.findViewById(R.id.btnItemDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_alarm, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.tvTime.text = String.format("%02d:%02d", item.hour, item.minute)
        holder.tvLabel.text = item.label
        holder.tvMeta.text = "${item.missionType.labelAr} • ${formatDays(item.daysOfWeek)}"

        holder.swEnabled.setOnCheckedChangeListener(null)
        holder.swEnabled.isChecked = item.enabled
        holder.swEnabled.setOnCheckedChangeListener { _, isChecked ->
            onToggle(item, isChecked)
        }

        holder.itemView.setOnClickListener { onEdit(item) }
        holder.btnTest.setOnClickListener { onTest(item) }
        holder.btnDelete.setOnClickListener { onDelete(item) }
    }

    private fun formatDays(days: Set<Int>): String {
        if (days.isEmpty()) return "مرة واحدة"
        if (days.size == 7) return "يومياً"
        val map = mapOf(
            Calendar.SATURDAY to "سبت",
            Calendar.SUNDAY to "أحد",
            Calendar.MONDAY to "إثنين",
            Calendar.TUESDAY to "ثلاثاء",
            Calendar.WEDNESDAY to "أربعاء",
            Calendar.THURSDAY to "خميس",
            Calendar.FRIDAY to "جمعة"
        )
        return days.sorted().mapNotNull { map[it] }.joinToString("، ")
    }
}
