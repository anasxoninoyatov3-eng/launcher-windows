package com.anasxon.win11launcher

import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

enum class GridMode {
    DESKTOP,
    START,
    RECENT,
    TASKBAR
}

class AppGridAdapter(
    private val mode: GridMode,
    private val onClick: (AppItem) -> Unit,
    private val onLongOrRightClick: (AppItem, View) -> Unit
) : ListAdapter<AppItem, AppGridAdapter.AppViewHolder>(DIFF_CALLBACK) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        return getItem(position).id.hashCode().toLong()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val layoutId = when (mode) {
            GridMode.DESKTOP -> R.layout.item_desktop_app
            GridMode.START -> R.layout.item_start_app
            GridMode.RECENT -> R.layout.item_recent_app
            GridMode.TASKBAR -> R.layout.item_taskbar_app
        }
        val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, onClick, onLongOrRightClick)
    }

    class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.appIcon)
        private val labelView: TextView? = itemView.findViewById(R.id.appLabel)
        private val activeIndicator: View? = itemView.findViewById(R.id.activeIndicator)

        fun bind(
            item: AppItem,
            onClick: (AppItem) -> Unit,
            onLongOrRightClick: (AppItem, View) -> Unit
        ) {
            if (item.cachedIcon != null) {
                iconView.setImageDrawable(item.cachedIcon)
            } else if (item.fallbackResIcon != 0) {
                iconView.setImageResource(item.fallbackResIcon)
            } else {
                iconView.setImageResource(android.R.drawable.sym_def_app_icon)
            }

            labelView?.text = item.label
            activeIndicator?.visibility =
                if (item.specialAction == SpecialAction.THIS_PC) View.VISIBLE else View.INVISIBLE

            itemView.setOnClickListener { onClick(item) }
            itemView.setOnLongClickListener {
                onLongOrRightClick(item, itemView)
                true
            }
            itemView.setOnGenericMotionListener { v, event ->
                if (event.actionMasked == MotionEvent.ACTION_BUTTON_PRESS &&
                    event.isButtonPressed(MotionEvent.BUTTON_SECONDARY)
                ) {
                    onLongOrRightClick(item, v)
                    true
                } else {
                    false
                }
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AppItem>() {
            override fun areItemsTheSame(oldItem: AppItem, newItem: AppItem): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: AppItem, newItem: AppItem): Boolean {
                return oldItem.label == newItem.label && oldItem.packageName == newItem.packageName
            }
        }
    }
}
