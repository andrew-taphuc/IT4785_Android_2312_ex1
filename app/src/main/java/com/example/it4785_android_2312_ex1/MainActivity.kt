package com.example.it4785_android_2312_ex1

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var currentPathView: TextView
    private lateinit var adapter: FileAdapter
    private var currentDirectory: File? = null

    companion object {
        private const val TAG = "MainActivity"
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            loadFiles()
        } else {
            Toast.makeText(this, getString(R.string.permission_required), Toast.LENGTH_LONG).show()
        }
    }

    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        Log.d(TAG, "manageStorageLauncher: Callback được gọi")
        val hasPermission = checkPermissions()
        Log.d(TAG, "manageStorageLauncher: Has permission = $hasPermission")
        if (hasPermission) {
            Log.d(TAG, "manageStorageLauncher: Đang load files")
            loadFiles()
        } else {
            Log.w(TAG, "manageStorageLauncher: Permission chưa được cấp")
            Toast.makeText(this, "Vui lòng cấp quyền truy cập bộ nhớ trong cài đặt", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        try {
            setSupportActionBar(findViewById(R.id.toolbar))

            recyclerView = findViewById(R.id.recyclerView)
            currentPathView = findViewById(R.id.currentPath)

            recyclerView.layoutManager = LinearLayoutManager(this)
            adapter = FileAdapter(this) { file ->
                onFileItemClick(file)
            }
            recyclerView.adapter = adapter

            // Xử lý back button
            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val rootDir = getStorageDirectory()
                    if (currentDirectory != null && currentDirectory?.absolutePath != rootDir.absolutePath) {
                        currentDirectory = currentDirectory?.parentFile
                        loadFiles()
                    } else {
                        finish()
                    }
                }
            })

            if (checkPermissions()) {
                loadFiles()
            } else {
                requestPermissions()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi khởi tạo: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun checkPermissions(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val hasPermission = Environment.isExternalStorageManager()
            Log.d(TAG, "checkPermissions: Android R+, isExternalStorageManager = $hasPermission")
            hasPermission
        } else {
            val readPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val writePermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            Log.d(TAG, "checkPermissions: Android < R, read=$readPermission, write=$writePermission")
            readPermission && writePermission
        }
        Log.d(TAG, "checkPermissions: Kết quả = $result")
        return result
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ cần MANAGE_EXTERNAL_STORAGE
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = "package:$packageName".toUri()
                manageStorageLauncher.launch(intent)
            } catch (_: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    manageStorageLauncher.launch(intent)
                } catch (_: Exception) {
                    Toast.makeText(this, "Không thể mở cài đặt quyền", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    private fun getStorageDirectory(): File {
        // Trên Android 10+ (API 29+), thư mục gốc có thể không truy cập được
        // Sử dụng thư mục Downloads làm thư mục mặc định vì nó dễ truy cập hơn
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ - sử dụng thư mục Downloads
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            Log.d(TAG, "getStorageDirectory: Android Q+, sử dụng Downloads: ${downloadsDir.absolutePath}")
            // Tạo thư mục nếu chưa tồn tại
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }
            downloadsDir
        } else {
            // Android < 10 - có thể truy cập thư mục gốc
            val storageDir = Environment.getExternalStorageDirectory()
            Log.d(TAG, "getStorageDirectory: Android < Q, path = ${storageDir.absolutePath}")
            storageDir
        }
    }

    private fun loadFiles() {
        Log.d(TAG, "loadFiles: Bắt đầu load files")
        try {
            val directory = currentDirectory ?: getStorageDirectory()
            currentDirectory = directory
            Log.d(TAG, "loadFiles: Directory = ${directory.absolutePath}")
            Log.d(TAG, "loadFiles: Directory exists = ${directory.exists()}")
            Log.d(TAG, "loadFiles: Directory canRead = ${directory.canRead()}")
            Log.d(TAG, "loadFiles: Directory canWrite = ${directory.canWrite()}")

            if (!directory.exists()) {
                Log.e(TAG, "loadFiles: Directory không tồn tại: ${directory.absolutePath}")
                Toast.makeText(this, "Thư mục không tồn tại: ${directory.absolutePath}", Toast.LENGTH_LONG).show()
                return
            }

            if (!directory.canRead()) {
                Log.e(TAG, "loadFiles: Không có quyền đọc directory: ${directory.absolutePath}")
                
                // Thử các thư mục công khai khác
                val alternativeDirs = listOf(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    getExternalFilesDir(null) // Thư mục riêng của app
                )
                
                for (altDir in alternativeDirs) {
                    if (altDir != null && altDir.exists() && altDir.canRead()) {
                        Log.d(TAG, "loadFiles: Chuyển sang thư mục thay thế: ${altDir.absolutePath}")
                        currentDirectory = altDir
                        loadFiles()
                        return
                    }
                }
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    if (!Environment.isExternalStorageManager()) {
                        Toast.makeText(this, "Cần quyền quản lý bộ nhớ. Vui lòng cấp quyền trong cài đặt.", Toast.LENGTH_LONG).show()
                        requestPermissions()
                        return
                    }
                }
                Toast.makeText(this, "Không có quyền truy cập thư mục. Vui lòng cấp quyền.", Toast.LENGTH_LONG).show()
                return
            }

            currentPathView.text = directory.absolutePath
            
            // Hiển thị nút back nếu không ở thư mục gốc
            val rootDir = getStorageDirectory()
            supportActionBar?.setDisplayHomeAsUpEnabled(
                directory.absolutePath != rootDir.absolutePath
            )

            Log.d(TAG, "loadFiles: Đang list files")
            val fileList = directory.listFiles()
            if (fileList == null) {
                Log.w(TAG, "loadFiles: listFiles() trả về null")
                adapter.updateFiles(emptyList())
                Toast.makeText(this, "Không thể đọc danh sách file", Toast.LENGTH_SHORT).show()
                return
            }

            Log.d(TAG, "loadFiles: Tìm thấy ${fileList.size} files")
            val files = fileList.sortedWith(compareBy(
                { !it.isDirectory },
                { it.name.lowercase() }
            )).toMutableList()

            // Thêm item ".." (thư mục cha) nếu không phải thư mục gốc
            val storageRoot = Environment.getExternalStorageDirectory()
            if (directory.absolutePath != rootDir.absolutePath && 
                directory.absolutePath != storageRoot.absolutePath && 
                directory.parentFile != null) {
                val parentDir = directory.parentFile
                if (parentDir != null && parentDir.exists() && parentDir.canRead()) {
                    // Tạo một File đặc biệt với tên ".." bằng cách tạo file tạm
                    // Sử dụng cách khác: tạo file với path đặc biệt
                    val parentFile = File(directory, "..")
                    // Override behavior bằng cách lưu parent directory
                    files.add(0, parentFile)
                    Log.d(TAG, "loadFiles: Đã thêm item '..' để quay lại thư mục cha: ${parentDir.absolutePath}")
                }
            }

            Log.d(TAG, "loadFiles: Đang update adapter với ${files.size} files")
            adapter.updateFiles(files, directory.parentFile) // Truyền parent directory để xử lý ".."
            Log.d(TAG, "loadFiles: Hoàn thành thành công")
        } catch (e: Exception) {
            Log.e(TAG, "loadFiles: Lỗi khi tải file", e)
            Toast.makeText(this, "Lỗi khi tải file: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun onFileItemClick(file: File) {
        if (file.isDirectory) {
            currentDirectory = file
            loadFiles()
        } else {
            val extension = file.extension.lowercase()
            when (extension) {
                "txt" -> {
                    val intent = Intent(this, ViewFileActivity::class.java)
                    intent.putExtra("file_path", file.absolutePath)
                    intent.putExtra("file_type", "text")
                    startActivity(intent)
                }
                "jpg", "jpeg", "png", "bmp" -> {
                    val intent = Intent(this, ViewFileActivity::class.java)
                    intent.putExtra("file_path", file.absolutePath)
                    intent.putExtra("file_type", "image")
                    startActivity(intent)
                }
                else -> {
                    Toast.makeText(this, "Không hỗ trợ loại file này", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        // Thêm submenu để chọn thư mục nhanh
        val navigateMenu = menu?.addSubMenu("Điều hướng")
        navigateMenu?.add("Downloads")?.setOnMenuItemClickListener {
            navigateToDirectory(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
            true
        }
        navigateMenu?.add("Documents")?.setOnMenuItemClickListener {
            navigateToDirectory(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS))
            true
        }
        navigateMenu?.add("Pictures")?.setOnMenuItemClickListener {
            navigateToDirectory(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES))
            true
        }
        navigateMenu?.add("Music")?.setOnMenuItemClickListener {
            navigateToDirectory(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC))
            true
        }
        navigateMenu?.add("DCIM")?.setOnMenuItemClickListener {
            navigateToDirectory(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM))
            true
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            navigateMenu?.add("Thư mục gốc")?.setOnMenuItemClickListener {
                navigateToDirectory(Environment.getExternalStorageDirectory())
                true
            }
        }
        return true
    }

    private fun navigateToDirectory(directory: File) {
        if (directory.exists() && directory.canRead()) {
            currentDirectory = directory
            loadFiles()
        } else {
            Toast.makeText(this, "Không thể truy cập thư mục: ${directory.absolutePath}", Toast.LENGTH_SHORT).show()
        }
    }

    fun showContextMenu(file: File) {
        val items = if (file.isDirectory) {
            arrayOf(
                getString(R.string.rename),
                getString(R.string.delete)
            )
        } else {
            arrayOf(
                getString(R.string.rename),
                getString(R.string.delete),
                getString(R.string.copy)
            )
        }

        AlertDialog.Builder(this)
            .setTitle(file.name)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> onRenameFile(file)
                    1 -> onDeleteFile(file)
                    2 -> if (!file.isDirectory) onCopyFile(file)
                }
            }
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.create_folder -> {
                showCreateFolderDialog()
                true
            }
            R.id.create_file -> {
                showCreateFileDialog()
                true
            }
            android.R.id.home -> {
                val rootDir = getStorageDirectory()
                if (currentDirectory != null && currentDirectory?.absolutePath != rootDir.absolutePath) {
                    currentDirectory = currentDirectory?.parentFile
                    loadFiles()
                    true
                } else {
                    false
                }
            }
            else -> super.onOptionsItemSelected(item)
        }
    }


    private fun showCreateFolderDialog() {
        val input = EditText(this)
        input.hint = getString(R.string.folder_name)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.create_folder))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val folderName = input.text.toString().trim()
                if (folderName.isNotEmpty()) {
                    createFolder(folderName)
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showCreateFileDialog() {
        val input = EditText(this)
        input.hint = getString(R.string.file_name)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.create_file))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val fileName = input.text.toString().trim()
                if (fileName.isNotEmpty()) {
                    createFile(fileName)
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun createFolder(folderName: String) {
        val directory = currentDirectory ?: getStorageDirectory()
        val newFolder = File(directory, folderName)
        
        if (newFolder.exists()) {
            Toast.makeText(this, "Thư mục đã tồn tại", Toast.LENGTH_SHORT).show()
            return
        }

        if (newFolder.mkdirs()) {
            Toast.makeText(this, "Tạo thư mục thành công", Toast.LENGTH_SHORT).show()
            loadFiles()
        } else {
            Toast.makeText(this, "Không thể tạo thư mục", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createFile(fileName: String) {
        val directory = currentDirectory ?: getStorageDirectory()
        val fileNameWithExt = if (!fileName.endsWith(".txt")) "$fileName.txt" else fileName
        val newFile = File(directory, fileNameWithExt)
        
        if (newFile.exists()) {
            Toast.makeText(this, "File đã tồn tại", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            if (newFile.createNewFile()) {
                Toast.makeText(this, "Tạo file thành công", Toast.LENGTH_SHORT).show()
                loadFiles()
            } else {
                Toast.makeText(this, "Không thể tạo file", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun onRenameFile(file: File) {
        val input = EditText(this)
        input.setText(file.name)
        input.selectAll()

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.rename))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty() && newName != file.name) {
                    renameFile(file, newName)
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    fun onDeleteFile(file: File) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.confirm_delete))
            .setMessage(getString(R.string.delete_message))
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                deleteFile(file)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    fun onCopyFile(file: File) {
        val directory = currentDirectory ?: getStorageDirectory()
        val files = directory.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: emptyList()
        
        if (files.isEmpty()) {
            Toast.makeText(this, "Không có thư mục nào để sao chép", Toast.LENGTH_SHORT).show()
            return
        }

        val folderNames = files.map { it.name }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.select_destination))
            .setItems(folderNames) { _, which ->
                val destinationFolder = files[which]
                copyFile(file, destinationFolder)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun renameFile(file: File, newName: String) {
        val newFile = File(file.parent, newName)
        if (newFile.exists()) {
            Toast.makeText(this, "Tên đã tồn tại", Toast.LENGTH_SHORT).show()
            return
        }

        if (file.renameTo(newFile)) {
            Toast.makeText(this, "Đổi tên thành công", Toast.LENGTH_SHORT).show()
            loadFiles()
        } else {
            Toast.makeText(this, "Không thể đổi tên", Toast.LENGTH_SHORT).show()
        }
    }

    private fun deleteFile(file: File) {
        if (file.delete()) {
            Toast.makeText(this, "Xóa thành công", Toast.LENGTH_SHORT).show()
            loadFiles()
        } else {
            Toast.makeText(this, "Không thể xóa", Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyFile(file: File, destinationFolder: File) {
        try {
            val destFile = File(destinationFolder, file.name)
            if (destFile.exists()) {
                Toast.makeText(this, "File đã tồn tại trong thư mục đích", Toast.LENGTH_SHORT).show()
                return
            }

            file.inputStream().use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Toast.makeText(this, "Sao chép thành công", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi sao chép: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
