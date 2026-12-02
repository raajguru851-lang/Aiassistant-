package com.example.aiassistant.planner

/** Daily Planner + Automation ka base (Phase 5, WorkManager/AlarmManager). */
data class Task(val title: String, val timeMillis: Long, val done: Boolean = false)
