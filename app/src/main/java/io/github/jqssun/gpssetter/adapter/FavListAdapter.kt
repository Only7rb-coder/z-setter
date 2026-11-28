package io.github.jqssun.gpssetter.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.jqssun.gpssetter.databinding.FavItemsBinding
import io.github.jqssun.gpssetter.room.Favorite
import io.github.jqssun.gpssetter.utils.LocationCoordinates

class FavListAdapter : ListAdapter<Favorite, FavListAdapter.ViewHolder>(FavoriteDiff) {
    var onItemClick: ((Favorite) -> Unit)? = null
    var onItemDelete: ((Favorite) -> Unit)? = null

    inner class ViewHolder(private val binding: FavItemsBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(favorite: Favorite) {
            binding.address.text = favorite.address
            binding.coordinates.text = LocationCoordinates.format(favorite.lat, favorite.lng)
            binding.root.setOnClickListener { onItemClick?.invoke(favorite) }
            binding.del.setOnClickListener { onItemDelete?.invoke(favorite) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(FavItemsBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    private object FavoriteDiff : DiffUtil.ItemCallback<Favorite>() {
        override fun areItemsTheSame(oldItem: Favorite, newItem: Favorite): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Favorite, newItem: Favorite): Boolean = oldItem == newItem
    }
}
