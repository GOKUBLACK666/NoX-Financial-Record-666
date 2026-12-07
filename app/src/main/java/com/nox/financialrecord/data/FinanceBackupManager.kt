package com.nox.financialrecord.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FinanceBackupManager {

    private fun escapeCsv(value: String): String {
        val safe = value.replace("\"", "\"\"")
        return "\"$safe\""
    }

    fun buildCsv(records: List<TransactionRecord>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine("id,date_time,wallet,type,amount,description,related_wallet")
        for (r in records) {
            val dt = sdf.format(Date(r.timestampMillis))
            sb.appendLine(
                listOf(
                    r.id.toString(),
                    escapeCsv(dt),
                    escapeCsv(r.wallet),
                    escapeCsv(r.type),
                    r.amount.toString(),
                    escapeCsv(r.description),
                    escapeCsv(r.relatedWallet ?: "")
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildBackupJson(records: List<TransactionRecord>): String {
        val root = JSONObject()
        root.put("app", "NoX Financial Record")
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val arr = JSONArray()
        for (r in records) {
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("wallet", r.wallet)
            obj.put("type", r.type)
            obj.put("amount", r.amount)
            obj.put("description", r.description)
            obj.put("timestampMillis", r.timestampMillis)
            if (r.relatedWallet != null) {
                obj.put("relatedWallet", r.relatedWallet)
            }
            arr.put(obj)
        }
        root.put("transactions", arr)
        return root.toString(2)
    }

    fun parseBackupJson(jsonText: String): Result<List<TransactionRecord>> {
        return try {
            val root = JSONObject(jsonText.trim())
            val arr = root.optJSONArray("transactions")
                ?: return Result.failure(IllegalArgumentException("Backup file mein transactions array nahi mila."))

            val list = mutableListOf<TransactionRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val wallet = obj.optString("wallet", "")
                val type = obj.optString("type", "")
                val amount = obj.optDouble("amount", -1.0)
                val desc = obj.optString("description", "")
                val ts = obj.optLong("timestampMillis", 0L)
                val related = if (obj.has("relatedWallet") && !obj.isNull("relatedWallet")) {
                    obj.optString("relatedWallet")
                } else {
                    null
                }

                if (wallet !in setOf(WalletType.CURRENT.name, WalletType.MY.name)) {
                    return Result.failure(IllegalArgumentException("Invalid wallet found in backup."))
                }
                if (type !in setOf(TransactionType.ADD.name, TransactionType.SPEND.name, TransactionType.TRANSFER.name)) {
                    return Result.failure(IllegalArgumentException("Invalid transaction type found in backup."))
                }
                if (amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
                    return Result.failure(IllegalArgumentException("Invalid amount found in backup."))
                }

                list.add(
                    TransactionRecord(
                        id = 0L,
                        wallet = wallet,
                        type = type,
                        amount = amount,
                        description = desc,
                        timestampMillis = if (ts > 0L) ts else System.currentTimeMillis(),
                        relatedWallet = related
                    )
                )
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun writeExportFile(context: Context, fileName: String, content: String): Result<File> {
        return try {
            val dir = File(context.getExternalFilesDir(null), "NoX_Exports")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val outFile = File(dir, fileName)
            outFile.writeText(content, Charsets.UTF_8)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
