package com.example.learning_thread_croutine

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.learning_thread_croutine.databinding.ItemFileBinding

/**
 * RecyclerView Adapter cho danh sách file
 * 
 * Sử dụng:
 * - ViewBinding (modern approach)
 * - DiffUtil (tối ưu performance)
 * - Click listeners (open file, more options)
 */
class FileAdapter(
    private val onItemClick: (FileModel) -> Unit,
    private val onMoreClick: (FileModel) -> Unit
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {
    
    private var files = listOf<FileModel>()
    
    /**
     * Update danh sách file với DiffUtil
     * DiffUtil sẽ tự động tính toán sự khác biệt và chỉ update những item thay đổi
     * -> Performance tốt hơn notifyDataSetChanged()
     */
    fun submitList(newFiles: List<FileModel>) {
        val diffCallback = FileDiffCallback(files, newFiles)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        
        files = newFiles
        diffResult.dispatchUpdatesTo(this)
    }
    
    /**
     * Get danh sách file hiện tại
     */
    fun getCurrentList(): List<FileModel> = files
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val binding = ItemFileBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FileViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        holder.bind(files[position])
    }
    
    override fun getItemCount(): Int = files.size
    
    /**
     * ViewHolder class
     * Giữ reference đến các View trong layout để tái sử dụng
     */
    inner class FileViewHolder(
        private val binding: ItemFileBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(fileModel: FileModel) {
            binding.apply {
                // Set icon
                ivFileIcon.setImageResource(fileModel.getIconResource())
                
                // Set file name
                tvFileName.text = fileModel.name
                
                // Set file info (size + date)
                tvFileInfo.text = buildString {
                    append(fileModel.getFormattedSize())
                    append(" • ")
                    append(fileModel.getFormattedDate())
                }
                
                // Click listener - mở file
                root.setOnClickListener {
                    onItemClick(fileModel)
                }
                
                // More button click listener
                btnMore.setOnClickListener {
                    onMoreClick(fileModel)
                }
            }
        }
    }
    
    /**
     * DiffUtil.Callback để tính toán sự khác biệt giữa 2 list
     * Giúp RecyclerView chỉ update những item thay đổi thay vì reload toàn bộ
     */
    private class FileDiffCallback(
        private val oldList: List<FileModel>,
        private val newList: List<FileModel>
    ) : DiffUtil.Callback() {
        
        override fun getOldListSize(): Int = oldList.size
        
        override fun getNewListSize(): Int = newList.size
        
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            // So sánh theo đường dẫn (unique identifier)
            return oldList[oldItemPosition].path == newList[newItemPosition].path
        }
        
        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            // So sánh toàn bộ nội dung
            val oldItem = oldList[oldItemPosition]
            val newItem = newList[newItemPosition]
            
            return oldItem.name == newItem.name &&
                    oldItem.size == newItem.size &&
                    oldItem.lastModified == newItem.lastModified
        }
    }
}

