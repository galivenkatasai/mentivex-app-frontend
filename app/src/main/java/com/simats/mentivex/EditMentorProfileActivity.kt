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
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.File
import androidx.exifinterface.media.ExifInterface
import com.yalantis.ucrop.UCrop
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.regex.Pattern

class EditMentorProfileActivity : AppCompatActivity() {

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
        uri?.let {
            startCrop(it)
        }
    }
    
    private val cropImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = UCrop.getOutput(result.data!!)
            resultUri?.let {
                processCroppedImage(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_edit_profile)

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
            val bitmap = decodeBase64ToBitmap(photoBase64)
            if (bitmap != null) {
                currentBitmap = bitmap
                imgEditProfilePhoto.setImageBitmap(bitmap)
                selectedBase64Image = photoBase64 // Keep existing if not changed
            }
        }
    }
    
    private fun startCrop(uri: Uri) {
        val destinationUri = Uri.fromFile(File(cacheDir, "cropped_image.jpg"))
        val options = UCrop.Options()
        options.setCircleDimmedLayer(true) // Round overlay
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
            selectedBase64Image = bitmapToBase64(bitmap)
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to load cropped image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processPickedImage(uri: Uri) {
        // This is now replaced by uCrop flow
    }

    private fun rotateCurrentImage() {
        val bitmap = currentBitmap ?: return
        val matrix = Matrix()
        matrix.postRotate(90f)
        
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        currentBitmap = rotated
        imgEditProfilePhoto.setImageBitmap(rotated)
        selectedBase64Image = bitmapToBase64(rotated)
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        val b = baos.toByteArray()
        return Base64.encodeToString(b, Base64.DEFAULT)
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

        // Step 1: Update Profile Data (Name, Email, Photo)
        val updateProfileReq = UpdateProfileRequest(
            email = oldEmail,
            name = newName,
            new_email = newEmail,
            profile_photo = selectedBase64Image
        )

        RetrofitClient.instance.updateProfile(updateProfileReq).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    
                    // Update Local SharedPreferences
                    val sharedPref = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
                    with(sharedPref.edit()) {
                        putString("user_name", newName)
                        putString("user_email", newEmail)
                        if (selectedBase64Image != null) {
                            putString("profile_photo", selectedBase64Image)
                        }
                        apply()
                    }
                    oldEmail = newEmail // Update reference in case of multi-updates

                    // Step 2: Update password if provided
                    if (newPassword.isNotEmpty()) {
                        updatePasswordCall(newEmail, newPassword)
                    } else {
                        ProgressManager.dismissProgress()
                        Toast.makeText(this@EditMentorProfileActivity, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                } else {
                    ProgressManager.dismissProgress()
                    val errorMsg = response.errorBody()?.string() ?: "Failed to update profile"
                    Toast.makeText(this@EditMentorProfileActivity, "Server Error: $errorMsg", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@EditMentorProfileActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updatePasswordCall(email: String, newPass: String) {
        val req = UpdatePasswordRequest(email, newPass)
        RetrofitClient.instance.updatePassword(req).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@EditMentorProfileActivity, "Profile and password updated!", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this@EditMentorProfileActivity, "Profile updated, but password failed", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@EditMentorProfileActivity, "Profile updated, but password network error", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Generic helper for picked URI (now handled by processPickedImage)
    private fun encodeImageToBase64(uri: Uri): String? {
        return try {
            val imageStream: InputStream? = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(imageStream)
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            val b = baos.toByteArray()
            Base64.encodeToString(b, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun decodeBase64ToBitmap(base64Str: String): Bitmap? {
        return try {
            val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
