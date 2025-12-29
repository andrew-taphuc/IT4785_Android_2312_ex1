package com.example.it4785_android_2312_ex1

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class FileAdapter(
    private val activity: MainActivity,
    private val onItemClick: (File) -> Unit
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {

    private var files: List<File> = emptyList()
    private var selectedFile: File? = null
    private var parentDirectory: File? = null

    inner class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView),
        View.OnClickListener, View.OnLongClickListener {
        val icon: ImageView = itemView.findViewById(R.id.icon)
        val fileName: TextView = itemView.findViewById(R.id.fileName)
        val fileInfo: TextView = itemView.findViewById(R.id.fileInfo)

        init {
            itemView.setOnClickListener(this)
            itemView.setOnLongClickListener(this)
        }

        override fun onClick(v: View?) {
            val position = adapterPosition
            if (position != RecyclerView.NO_POSITION) {
                val file = files[position]
                // Nếu là item "..", truyền parent directory thực tế
                if (file.name == ".." && parentDirectory != null) {
                    onItemClick(parentDirectory!!)
                } else {
                    onItemClick(file)
                }
            }
        }

        override fun onLongClick(v: View?): Boolean {
            val position = adapterPosition
            if (position != RecyclerView.NO_POSITION) {
                selectedFile = files[position]
                activity.showContextMenu(selectedFile!!)
                return true
            }
            return false
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_file, parent, false)
        return FileViewHolder(view)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val file = files[position]
        
        // Xử lý đặc biệt cho item ".."
        val isParentDir = file.name == ".." && parentDirectory != null
        if (isParentDir) {
            holder.fileName.text = ".."
            holder.icon.setImageResource(android.R.drawable.ic_menu_view)
            holder.fileInfo.text = "Thư mục cha"
        } else {
            holder.fileName.text = file.name

            if (file.isDirectory) {
                holder.icon.setImageResource(android.R.drawable.ic_menu_view)
                val fileCount = file.listFiles()?.size ?: 0
                holder.fileInfo.text = "$fileCount mục"
            } else {
                val extension = file.extension.lowercase()
                val iconRes = when (extension) {
                    "txt" -> android.R.drawable.ic_menu_edit
                    "jpg", "jpeg", "png", "bmp" -> android.R.drawable.ic_menu_gallery
                    else -> android.R.drawable.ic_menu_agenda
                }
                holder.icon.setImageResource(iconRes)
                val size = file.length()
                val sizeText = when {
                    size < 1024 -> "$size B"
                    size < 1024 * 1024 -> "${size / 1024} KB"
                    else -> "${size / (1024 * 1024)} MB"
                }
                val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                val dateText = dateFormat.format(file.lastModified())
                holder.fileInfo.text = "$sizeText - $dateText"
            }
        }
    }

    override fun getItemCount(): Int = files.size

    fun updateFiles(newFiles: List<File>, parentDir: File? = null) {
        files = newFiles
        parentDirectory = parentDir
        notifyDataSetChanged()
    }

    fun getSelectedFile(): File? = selectedFile
}

