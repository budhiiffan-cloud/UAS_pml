package iffan.budhi.uas_pml.data.local.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import iffan.budhi.uas_pml.data.local.security.AesCryptoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalCartItem(
    val idProduk: Int,
    val namaProduk: String,
    val satuan: String,
    val harga: Long,
    val jumlah: Double,
    val gambarUrl: String?,
    val moqRestoran: Double?,
    val moqLuarNegeri: Double?
)

data class EncryptedMasterRecord(
    val idUser: Int,
    val namaPlain: String,
    val noHpPlain: String,
    val alamatPlain: String,
    val noHpCipher: String,
    val alamatCipher: String,
    val updatedAt: Long
)

data class LocalThreadTransaction(
    val idTran: String,
    val batchId: String,
    val idProduk: Int,
    val namaProdukCipher: String,
    val namaProdukPlain: String,
    val jumlah: Int,
    val harga: Long,
    val total: Long,
    val mode: String,
    val catatanCipher: String,
    val catatanPlain: String,
    val synced: Boolean,
    val durationMs: Long,
    val createdAt: Long
)

/**
 * Database SQLite lokal dengan operasi CRUD (Insert, Update, Delete, Select)
 * berbasis Kotlin Coroutines (Dispatchers.IO) serta enkripsi AES pada data master & transaksi.
 */
class TamafarmSqliteDb(context: Context) : SQLiteOpenHelper(context, "tamafarm_local.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE cart_items (
                id_produk INTEGER PRIMARY KEY,
                nama_produk TEXT NOT NULL,
                satuan TEXT NOT NULL,
                harga INTEGER NOT NULL,
                jumlah REAL NOT NULL,
                gambar_url TEXT,
                moq_restoran REAL,
                moq_luar_negeri REAL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE encrypted_master_profile (
                id_user INTEGER PRIMARY KEY,
                nama_enc TEXT NOT NULL,
                no_hp_enc TEXT NOT NULL,
                alamat_enc TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE encrypted_transactions (
                id_tran TEXT PRIMARY KEY,
                batch_id TEXT NOT NULL,
                id_produk INTEGER NOT NULL,
                nama_produk_enc TEXT NOT NULL,
                jumlah INTEGER NOT NULL,
                harga INTEGER NOT NULL,
                total INTEGER NOT NULL,
                mode TEXT NOT NULL,
                catatan_enc TEXT NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS cart_items")
        db.execSQL("DROP TABLE IF EXISTS encrypted_master_profile")
        db.execSQL("DROP TABLE IF EXISTS encrypted_transactions")
        onCreate(db)
    }

    // --- CRUD KERANJANG (COROUTINE Dispatchers.IO) ---

    suspend fun getCartItems(): List<LocalCartItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<LocalCartItem>()
        readableDatabase.rawQuery("SELECT * FROM cart_items ORDER BY id_produk ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    LocalCartItem(
                        idProduk = c.getInt(c.getColumnIndexOrThrow("id_produk")),
                        namaProduk = c.getString(c.getColumnIndexOrThrow("nama_produk")),
                        satuan = c.getString(c.getColumnIndexOrThrow("satuan")),
                        harga = c.getLong(c.getColumnIndexOrThrow("harga")),
                        jumlah = c.getDouble(c.getColumnIndexOrThrow("jumlah")),
                        gambarUrl = c.getString(c.getColumnIndexOrThrow("gambar_url")),
                        moqRestoran = c.getColumnIndexOrThrow("moq_restoran").let { if (c.isNull(it)) null else c.getDouble(it) },
                        moqLuarNegeri = c.getColumnIndexOrThrow("moq_luar_negeri").let { if (c.isNull(it)) null else c.getDouble(it) }
                    )
                )
            }
        }
        list
    }

    suspend fun upsertCartItem(item: LocalCartItem) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply {
            put("id_produk", item.idProduk)
            put("nama_produk", item.namaProduk)
            put("satuan", item.satuan)
            put("harga", item.harga)
            put("jumlah", item.jumlah)
            put("gambar_url", item.gambarUrl)
            put("moq_restoran", item.moqRestoran)
            put("moq_luar_negeri", item.moqLuarNegeri)
        }
        writableDatabase.insertWithOnConflict("cart_items", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun updateCartQty(idProduk: Int, jumlah: Double) = withContext(Dispatchers.IO) {
        if (jumlah <= 0.0) {
            writableDatabase.delete("cart_items", "id_produk = ?", arrayOf(idProduk.toString()))
        } else {
            val cv = ContentValues().apply { put("jumlah", jumlah) }
            writableDatabase.update("cart_items", cv, "id_produk = ?", arrayOf(idProduk.toString()))
        }
    }

    suspend fun deleteCartItem(idProduk: Int) = withContext(Dispatchers.IO) {
        writableDatabase.delete("cart_items", "id_produk = ?", arrayOf(idProduk.toString()))
    }

    suspend fun clearCart() = withContext(Dispatchers.IO) {
        writableDatabase.delete("cart_items", null, null)
    }

    // --- CRUD DATA MASTER TERENKRIPSI AES ---

    suspend fun saveEncryptedMasterProfile(
        idUser: Int,
        nama: String,
        noHp: String,
        alamat: String
    ) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply {
            put("id_user", idUser)
            put("nama_enc", AesCryptoHelper.encrypt(nama))
            put("no_hp_enc", AesCryptoHelper.encrypt(noHp))
            put("alamat_enc", AesCryptoHelper.encrypt(alamat))
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            "encrypted_master_profile",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    suspend fun getEncryptedMasterProfile(idUser: Int): EncryptedMasterRecord? = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery(
            "SELECT * FROM encrypted_master_profile WHERE id_user = ? LIMIT 1",
            arrayOf(idUser.toString())
        ).use { c ->
            if (!c.moveToFirst()) return@withContext null
            val namaCipher = c.getString(c.getColumnIndexOrThrow("nama_enc"))
            val hpCipher = c.getString(c.getColumnIndexOrThrow("no_hp_enc"))
            val alamatCipher = c.getString(c.getColumnIndexOrThrow("alamat_enc"))
            EncryptedMasterRecord(
                idUser = idUser,
                namaPlain = AesCryptoHelper.decrypt(namaCipher),
                noHpPlain = AesCryptoHelper.decrypt(hpCipher),
                alamatPlain = AesCryptoHelper.decrypt(alamatCipher),
                noHpCipher = hpCipher,
                alamatCipher = alamatCipher,
                updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
            )
        }
    }

    // --- CRUD TRANSAKSI TERENKRIPSI AES + BENCHMARK COROUTINE ---

    suspend fun insertTransaction(
        idTran: String,
        batchId: String,
        idProduk: Int,
        namaProduk: String,
        jumlah: Int,
        harga: Long,
        mode: String,
        catatan: String,
        synced: Boolean,
        durationMs: Long
    ) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply {
            put("id_tran", idTran)
            put("batch_id", batchId)
            put("id_produk", idProduk)
            put("nama_produk_enc", AesCryptoHelper.encrypt(namaProduk))
            put("jumlah", jumlah)
            put("harga", harga)
            put("total", jumlah * harga)
            put("mode", mode)
            put("catatan_enc", AesCryptoHelper.encrypt(catatan))
            put("synced", if (synced) 1 else 0)
            put("duration_ms", durationMs)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            "encrypted_transactions",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    suspend fun updateTransactionNote(idTran: String, catatanBaru: String) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply {
            put("catatan_enc", AesCryptoHelper.encrypt(catatanBaru))
        }
        writableDatabase.update("encrypted_transactions", cv, "id_tran = ?", arrayOf(idTran))
    }

    suspend fun markTransactionSynced(idTran: String) = withContext(Dispatchers.IO) {
        val cv = ContentValues().apply { put("synced", 1) }
        writableDatabase.update("encrypted_transactions", cv, "id_tran = ?", arrayOf(idTran))
    }

    suspend fun deleteTransaction(idTran: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("encrypted_transactions", "id_tran = ?", arrayOf(idTran))
    }

    suspend fun selectTransactions(): List<LocalThreadTransaction> = withContext(Dispatchers.IO) {
        val list = mutableListOf<LocalThreadTransaction>()
        readableDatabase.rawQuery(
            "SELECT * FROM encrypted_transactions ORDER BY created_at DESC LIMIT 50",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val namaCipher = c.getString(c.getColumnIndexOrThrow("nama_produk_enc"))
                val catatanCipher = c.getString(c.getColumnIndexOrThrow("catatan_enc"))
                list.add(
                    LocalThreadTransaction(
                        idTran = c.getString(c.getColumnIndexOrThrow("id_tran")),
                        batchId = c.getString(c.getColumnIndexOrThrow("batch_id")),
                        idProduk = c.getInt(c.getColumnIndexOrThrow("id_produk")),
                        namaProdukCipher = namaCipher,
                        namaProdukPlain = AesCryptoHelper.decrypt(namaCipher),
                        jumlah = c.getInt(c.getColumnIndexOrThrow("jumlah")),
                        harga = c.getLong(c.getColumnIndexOrThrow("harga")),
                        total = c.getLong(c.getColumnIndexOrThrow("total")),
                        mode = c.getString(c.getColumnIndexOrThrow("mode")),
                        catatanCipher = catatanCipher,
                        catatanPlain = AesCryptoHelper.decrypt(catatanCipher),
                        synced = c.getInt(c.getColumnIndexOrThrow("synced")) == 1,
                        durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        list
    }
}
