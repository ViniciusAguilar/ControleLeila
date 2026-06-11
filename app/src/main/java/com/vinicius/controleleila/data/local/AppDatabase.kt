package com.vinicius.controleleila.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.vinicius.controleleila.data.local.dao.FinanceDao
import com.vinicius.controleleila.data.local.entity.*
import net.sqlcipher.database.SupportFactory
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

@Database(entities = [
    Card::class,
    UserProfile::class,
    Expense::class,
    Investment::class,
    Bill::class,
    BillPayment::class], version = 15, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
                
                val sharedPreferences = EncryptedSharedPreferences.create(
                    "secret_shared_prefs",
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )

                var passphrase = sharedPreferences.getString("db_passphrase", null)
                if (passphrase == null) {
                    passphrase = java.util.UUID.randomUUID().toString()
                    sharedPreferences.edit().putString("db_passphrase", passphrase).apply()
                }

                val factory = SupportFactory(passphrase.toByteArray())

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "finance_db"
                )
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration() // Reset data on version change
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
