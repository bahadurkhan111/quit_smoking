package com.spendwise.app.data

import android.util.Base64
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class WrongPasswordException : Exception("Wrong password")
class InvalidBackupException(message: String) : Exception(message)

/** What a backup file holds, used to show a summary before restoring. */
data class BackupContents(
    val currency: String,
    val txns: List<Txn>,
    val budgets: List<Budget>,
    val goals: List<Goal>,
    val recurring: List<Recurring>,
    val categories: List<CustomCategory>,
    val exportedAt: Long,
    val debts: List<Debt> = emptyList(),
    val committees: List<Committee> = emptyList(),
)

/**
 * Backup files are JSON. With a password they are encrypted with AES-256-GCM,
 * using a key derived from the password with PBKDF2 (120,000 rounds).
 */
object Backup {
    private const val ITERATIONS = 120_000

    suspend fun export(db: AppDatabase, currency: String, password: String?): String {
        val dao = db.dao()
        val root = JSONObject()
            .put("app", "spendwise")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("currency", currency)
            .put("transactions", JSONArray(dao.allTxns().map { it.toJson() }))
            .put("budgets", JSONArray(dao.allBudgets().map { JSONObject().put("category", it.category).put("monthlyLimit", it.monthlyLimit) }))
            .put("goals", JSONArray(dao.allGoals().map { it.toJson() }))
            .put("recurring", JSONArray(dao.recurringNow().map { it.toJson() }))
            .put("categories", JSONArray(dao.allCategories().map { it.toJson() }))
            .put("debts", JSONArray(dao.allDebts().map { it.toJson() }))
            .put("committees", JSONArray(dao.allCommittees().map { it.toJson() }))
        val plain = root.toString()
        return if (password.isNullOrEmpty()) plain else encrypt(plain, password)
    }

    fun isEncrypted(text: String): Boolean =
        runCatching { JSONObject(text).optBoolean("encrypted", false) }.getOrDefault(false)

    /** Parses a backup file. Pass the password if [isEncrypted] says it needs one. */
    fun read(text: String, password: String?): BackupContents {
        val outer = runCatching { JSONObject(text) }.getOrElse { throw InvalidBackupException("This isn't a Spendwise backup file.") }
        if (outer.optString("app") != "spendwise") throw InvalidBackupException("This isn't a Spendwise backup file.")
        val root = if (outer.optBoolean("encrypted", false)) {
            if (password.isNullOrEmpty()) throw WrongPasswordException()
            JSONObject(decrypt(outer, password))
        } else {
            outer
        }
        return BackupContents(
            currency = root.optString("currency", "PKR"),
            txns = root.optJSONArray("transactions").objects().map { o ->
                Txn(
                    id = o.getLong("id"), amount = o.getDouble("amount"), isIncome = o.getBoolean("isIncome"),
                    category = o.getString("category"), note = o.optString("note"), date = o.getLong("date"),
                    origCurrency = o.optString("origCurrency", ""), origAmount = o.optDouble("origAmount", 0.0),
                )
            },
            budgets = root.optJSONArray("budgets").objects().map { Budget(it.getString("category"), it.getDouble("monthlyLimit")) },
            goals = root.optJSONArray("goals").objects().map {
                Goal(it.getLong("id"), it.getString("name"), it.getDouble("target"), it.getDouble("saved"), it.optInt("colorIndex"))
            },
            recurring = root.optJSONArray("recurring").objects().map {
                Recurring(
                    id = it.getLong("id"), amount = it.getDouble("amount"), isIncome = it.getBoolean("isIncome"),
                    category = it.getString("category"), note = it.optString("note"), frequency = it.getString("frequency"),
                    nextDate = it.getLong("nextDate"), anchorDay = it.getInt("anchorDay"), active = it.getBoolean("active"),
                )
            },
            categories = root.optJSONArray("categories").objects().map {
                CustomCategory(it.getLong("id"), it.getString("name"), it.getBoolean("isIncome"), it.getString("icon"), it.getLong("color"))
            },
            exportedAt = root.optLong("exportedAt"),
            debts = root.optJSONArray("debts").objects().map {
                Debt(
                    id = it.getLong("id"), person = it.getString("person"), amount = it.getDouble("amount"),
                    repaid = it.optDouble("repaid", 0.0), lent = it.getBoolean("lent"), note = it.optString("note"),
                    dueDate = it.optLong("dueDate"), createdAt = it.optLong("createdAt"), settled = it.optBoolean("settled"),
                )
            },
            committees = root.optJSONArray("committees").objects().map {
                Committee(
                    id = it.getLong("id"), name = it.getString("name"), monthly = it.getDouble("monthly"),
                    members = it.getInt("members"), startMonth = it.getString("startMonth"), myTurn = it.getInt("myTurn"),
                    payDay = it.getInt("payDay"), paidCount = it.optInt("paidCount"), lastPaid = it.optString("lastPaid"),
                    payoutReceived = it.optBoolean("payoutReceived"),
                )
            },
        )
    }

    /** Replaces everything on this phone with the backup. */
    suspend fun restore(db: AppDatabase, contents: BackupContents) {
        val dao = db.dao()
        db.withTransaction {
            dao.clearTxns(); dao.clearBudgets(); dao.clearGoals(); dao.clearRecurring(); dao.clearCategories()
            dao.clearDebts(); dao.clearCommittees()
            dao.upsertDebts(contents.debts)
            dao.upsertCommittees(contents.committees)
            dao.upsertCategories(contents.categories)
            dao.upsertTxns(contents.txns)
            dao.upsertBudgets(contents.budgets)
            dao.upsertGoals(contents.goals)
            dao.upsertRecurringList(contents.recurring)
        }
    }

    // ---- crypto ----

    private fun key(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun encrypt(plain: String, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        val data = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("app", "spendwise")
            .put("encrypted", true)
            .put("salt", b64(salt))
            .put("iv", b64(iv))
            .put("data", b64(data))
            .toString()
    }

    private fun decrypt(outer: JSONObject, password: String): String {
        val salt = unb64(outer.getString("salt"))
        val iv = unb64(outer.getString("iv"))
        val data = unb64(outer.getString("data"))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        return try {
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (e: Exception) {
            throw WrongPasswordException()
        }
    }

    private fun b64(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun unb64(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun Txn.toJson() = JSONObject()
        .put("id", id).put("amount", amount).put("isIncome", isIncome).put("category", category)
        .put("note", note).put("date", date).put("origCurrency", origCurrency).put("origAmount", origAmount)

    private fun Goal.toJson() = JSONObject()
        .put("id", id).put("name", name).put("target", target).put("saved", saved).put("colorIndex", colorIndex)

    private fun Recurring.toJson() = JSONObject()
        .put("id", id).put("amount", amount).put("isIncome", isIncome).put("category", category).put("note", note)
        .put("frequency", frequency).put("nextDate", nextDate).put("anchorDay", anchorDay).put("active", active)

    private fun Debt.toJson() = JSONObject()
        .put("id", id).put("person", person).put("amount", amount).put("repaid", repaid).put("lent", lent)
        .put("note", note).put("dueDate", dueDate).put("createdAt", createdAt).put("settled", settled)

    private fun Committee.toJson() = JSONObject()
        .put("id", id).put("name", name).put("monthly", monthly).put("members", members).put("startMonth", startMonth)
        .put("myTurn", myTurn).put("payDay", payDay).put("paidCount", paidCount).put("lastPaid", lastPaid)
        .put("payoutReceived", payoutReceived)

    private fun CustomCategory.toJson() = JSONObject()
        .put("id", id).put("name", name).put("isIncome", isIncome).put("icon", icon).put("color", color)
}
