package com.simats.mentivex

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton
import com.yalantis.ucrop.UCrop
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.regex.Pattern

class EditProfileActivity : AppCompatActivity() {

    private lateinit var etEditName: EditText
    private lateinit var etEditEmail: EditText
    private lateinit var etEditPassword: EditText
    private lateinit var etEditPasswordConfirm: EditText
    private lateinit var imgEditProfilePhoto: ImageView
    private lateinit var btnUpdateProfile: MaterialButton
    private lateinit var btnChangePhoto: ImageView
    private lateinit var btnRotatePhoto: ImageView
    
    private var currentBitmap: Bitmap? = null
    private var selectedBase64Image: String? = null
    private var oldEmail: String = ""
    
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { startCrop(it) }
    }
    
    private val cropImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = UCrop.getOutput(result.data!!)
            resultUri?.let { processCroppedImage(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        val toolbar = findViewById<Toolbar>(R.id.toolbarEditProfile)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        etEditName = findViewById(R.id.etEditName)
        etEditEmail = findViewById(R.id.etEditEmail)
        etEditPassword = findViewById(R.id.etEditPassword)
        etEditPasswordConfirm = findViewById(R.id.etEditPasswordConfirm)
        imgEditProfilePhoto = findViewById(R.id.imgEditProfilePhoto)
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile)
        btnChangePhoto = findViewById(R.id.btnChangePhoto)
        btnRotatePhoto = findViewById(R.id.btnRotatePhoto)

        loadCurrentData()

        btnChangePhoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
        
        btnRotatePhoto.setOnClickListener {
            rotateCurrentImage()
        }

        btnUpdateProfile.setOnClickListener {
            validateAndUpdate()
        }
    }

    private fun loadCurrentData() {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        oldEmail = sharedPref.getString("user_email", "") ?: ""
        val name = sharedPref.getString("user_name", "")
        val photoBase64 = sharedPref.getString("profile_photo", "")

        etEditName.setText(name)
        etEditEmail.setText(oldEmail)

        if (!photoBase64.isNullOrEmpty()) {
            val decodedBytes = Base64.decode(photoBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            if (bitmap != null) {
                currentBitmap = bitmap
                imgEditProfilePhoto.setImageBitmap(bitmap)
                selectedBase64Image = photoBase64
            }
        }
    }
    
    private fun startCrop(uri: Uri) {
        val destinationUri = Uri.fromFile(File(cacheDir, "cropped_image_user.jpg"))
        val options = UCrop.Options()
        options.setCircleDimmedLayer(true)
        options.setShowCropFrame(false)
        options.setCompressionFormat(Bitmap.CompressFormat.JPEG)
        options.setCompressionQuality(80)
        options.setToolbarColor(getColor(R.color.roadmap_primary))
        options.setToolbarWidgetColor(getColor(R.color.white))

        val uCropIntent = UCrop.of(uri, destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(500, 500)
            .withOptions(options)
            .getIntent(this)
            
        cropImageLauncher.launch(uCropIntent)
    }

    private fun processCroppedImage(uri: Uri) {
        try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            currentBitmap = bitmap
            imgEditProfilePhoto.setImageBitmap(bitmap)
            
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            selectedBase64Image = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT)
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to load cropped image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun rotateCurrentImage() {
        val bitmap = currentBitmap ?: return
        val matrix = Matrix()
        matrix.postRotate(90f)
        
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        currentBitmap = rotated
        imgEditProfilePhoto.setImageBitmap(rotated)
        
        val baos = ByteArrayOutputStream()
        rotated.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        selectedBase64Image = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT)
    }

    private fun validateAndUpdate() {
        val newName = etEditName.text.toString().trim()
        val newEmail = etEditEmail.text.toString().trim()
        val newPassword = etEditPassword.text.toString().trim()
        val confirmPassword = etEditPasswordConfirm.text.toString().trim()

        if (newName.isEmpty() || newEmail.isEmpty()) {
            Toast.makeText(this, "Name and Email cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword.isNotEmpty()) {
            if (newPassword != confirmPassword) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                return
            }
            val passwordRegex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#\$%&*!])[A-Za-z\\d@#\$%&*!]{8,16}\$"
            if (!Pattern.matches(passwordRegex, newPassword)) {
                Toast.makeText(this, "Password must be 8-16 chars, 1 uppercase, 1 lowercase, 1 number, 1 special.", Toast.LENGTH_LONG).show()
                return
            }
        }

        ProgressManager.showProgress(this, "Updating profile...")

        val updateProfileReq = UpdateProfileRequest(
            email = oldEmail,
            name = newName,
            new_email = newEmail,
            profile_photo = selectedBase64Image
        )

        RetrofitClient.instance.updateProfile(updateProfileReq).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    
                    val sharedPref = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
                    with(sharedPref.edit()) {
                        putString("user_name", newName)
                        putString("user_email", newEmail)
                        if (selectedBase64Image != null) {
                            putString("profile_photo", selectedBase64Image)
                        }
                        apply()
                    }
                    
                    if (newPassword.isNotEmpty()) {
                        updatePasswordCall(newEmail, newPassword)
                    } else {
                        ProgressManager.dismissProgress()
                        Toast.makeText(this@EditProfileActivity, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                } else {
                    ProgressManager.dismissProgress()
                    Toast.makeText(this@EditProfileActivity, "Failed to update profile", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@EditProfileActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updatePasswordCall(email: String, newPass: String) {
        val req = UpdatePasswordRequest(email, newPass)
        RetrofitClient.instance.updatePassword(req).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@EditProfileActivity, "Profile and password updated!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@EditProfileActivity, "Profile updated, but password failed", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@EditProfileActivity, "Network error for password update", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
