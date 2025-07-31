package com.adso.estiloslili

import android.R.attr.spacing
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

class SpacingItemDecoration(private val spacing: Int) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        super.getItemOffsets(outRect, view, parent, state)

        val position = parent.getChildAdapterPosition(view)
        val totalSpanCount = 2

        outRect.left = spacing
        outRect.right = spacing
        outRect.bottom = spacing * 2

        if (position < totalSpanCount) {
            outRect.top = spacing * 2
        } else {
            outRect.top = 0
        }
    }
}