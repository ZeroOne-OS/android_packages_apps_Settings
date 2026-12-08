/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-License-Identifier: GPL-3.0
 */

package com.android.settings.biometrics.fingerprint.udfps

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment

/**
 * Grid of the fingerprint icons in [UdfpsCustomizationPreferenceController.ICONS_PACKAGE],
 * writing the chosen index to Settings.System.UDFPS_ICON. Index 0 is SystemUI's default icon,
 * the glow ring, so its tile shows the glow ring instead of the pack's first drawable.
 */
class UdfpsIconPicker : SettingsPreferenceFragment() {

    private val udfpsPkg = UdfpsCustomizationPreferenceController.ICONS_PACKAGE

    private var udfpsCtx: Context? = null

    private val items = ArrayList<IconItem>(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requireActivity().setTitle(R.string.udfps_icon_picker_title)
        loadResources()
    }

    private fun loadResources() {
        items.clear()
        val host = activity ?: return

        try {
            val pkgCtx = host.createPackageContext(udfpsPkg, Context.CONTEXT_IGNORE_SECURITY)
            val res = pkgCtx.resources

            val arrayId = res.getIdentifier("udfps_icons", "array", udfpsPkg)
            if (arrayId == 0) {
                udfpsCtx = null
                return
            }

            val iconNames = res.getStringArray(arrayId)
            udfpsCtx = pkgCtx

            iconNames.forEachIndexed { index, name ->
                val id = res.getIdentifier(name, "drawable", udfpsPkg)
                items.add(IconItem(index = index, name = name, drawableId = id))
            }
        } catch (_: PackageManager.NameNotFoundException) {
            udfpsCtx = null
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.udfps_picker_grid, container, false)
        val rv = view.findViewById<RecyclerView>(R.id.udfps_picker_list)

        val spanCount =
            if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 4
            else 3

        rv.layoutManager = GridLayoutManager(requireContext(), spanCount)

        val adapter = UdfpsIconAdapter(
            contentResolver = requireContext().contentResolver,
            iconLoader = { item -> getIconDrawable(item) }
        )
        rv.adapter = adapter
        adapter.submitList(items.toList())

        return view
    }

    private fun getIconDrawable(item: IconItem): Drawable? {
        if (item.index == 0) {
            return requireContext().getDrawable(R.drawable.udfps_glow_ring_preview)
        }
        val c = udfpsCtx ?: return null
        if (item.drawableId == 0) return null
        return try {
            c.getDrawable(item.drawableId)
        } catch (_: Resources.NotFoundException) {
            null
        }
    }

    override fun getMetricsCategory(): Int = MetricsEvent.DERPFEST

    private data class IconItem(
        val index: Int,
        val name: String,
        @DrawableRes val drawableId: Int
    )

    private class UdfpsIconAdapter(
        private val contentResolver: ContentResolver,
        private val iconLoader: (IconItem) -> Drawable?
    ) : ListAdapter<IconItem, UdfpsIconAdapter.VH>(DIFF) {

        private var selectedPos: Int = -1

        init {
            setHasStableIds(true)
        }

        override fun getItemId(position: Int): Long = getItem(position).index.toLong()

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.udfps_picker_option, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = getItem(position)

            if (selectedPos == -1) {
                selectedPos = Settings.System.getIntForUser(
                    contentResolver,
                    Settings.System.UDFPS_ICON,
                    0,
                    UserHandle.USER_CURRENT
                )
            }

            holder.image.setImageDrawable(iconLoader(item))
            holder.image.setPadding(20, 20, 20, 20)
            if (item.index == 0) {
                holder.name.setText(R.string.udfps_icon_default)
                holder.name.visibility = View.VISIBLE
            } else {
                holder.name.visibility = View.GONE
            }

            holder.itemView.isActivated = (position == selectedPos)

            holder.itemView.setOnClickListener {
                val old = selectedPos
                selectedPos = holder.bindingAdapterPosition
                if (old != -1) notifyItemChanged(old)
                notifyItemChanged(selectedPos)

                Settings.System.putIntForUser(
                    contentResolver,
                    Settings.System.UDFPS_ICON,
                    selectedPos,
                    UserHandle.USER_CURRENT
                )
            }
        }

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val name: TextView = itemView.findViewById(R.id.udfps_option_label)
            val image: ImageView = itemView.findViewById(R.id.udfps_option_thumbnail)
        }

        private companion object {
            val DIFF = object : DiffUtil.ItemCallback<IconItem>() {
                override fun areItemsTheSame(oldItem: IconItem, newItem: IconItem): Boolean =
                    oldItem.index == newItem.index

                override fun areContentsTheSame(oldItem: IconItem, newItem: IconItem): Boolean =
                    oldItem == newItem
            }
        }
    }
}
