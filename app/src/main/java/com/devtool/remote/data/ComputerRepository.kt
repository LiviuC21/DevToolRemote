package com.devtool.remote.data

import android.content.Context
import android.content.SharedPreferences
import com.devtool.remote.model.Computer
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type

class ComputerRepository(private val context: Context) {

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("devtool_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getComputers(): List<Computer> {
        val json = sharedPreferences.getString("computers", "[]")
        val type: Type = object : TypeToken<List<Computer>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveComputer(computer: Computer) {
        val computers = getComputers().toMutableList()
        val existingComputerIndex = computers.indexOfFirst { it.id == computer.id }
        if (existingComputerIndex != -1) {
            computers[existingComputerIndex] = computer
        } else {
            computers.add(computer)
        }
        val json = gson.toJson(computers)
        sharedPreferences.edit().putString("computers", json).apply()
    }

    fun deleteComputer(id: String) {
        val computers = getComputers().toMutableList()
        computers.removeIf { it.id == id }
        val json = gson.toJson(computers)
        sharedPreferences.edit().putString("computers", json).apply()
    }

    fun getActiveComputerId(): String? {
        return sharedPreferences.getString("active_computer_id", null)
    }

    fun setActiveComputerId(id: String?) {
        sharedPreferences.edit().putString("active_computer_id", id).apply()
    }
}
