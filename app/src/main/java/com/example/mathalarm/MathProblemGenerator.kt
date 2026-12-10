package com.example.mathalarm

import kotlin.random.Random

data class MathProblem(val question: String, val answer: Int)

object MathProblemGenerator {
    fun generate(difficulty: MathDifficulty): MathProblem {
        return when (difficulty) {
            MathDifficulty.EASY -> {
                val a = Random.nextInt(12, 55)
                val b = Random.nextInt(10, 45)
                if (Random.nextBoolean()) MathProblem("$a + $b = ?", a + b)
                else {
                    val big = maxOf(a, b)
                    val small = minOf(a, b)
                    MathProblem("$big - $small = ?", big - small)
                }
            }
            MathDifficulty.MEDIUM -> {
                val a = Random.nextInt(4, 15)
                val b = Random.nextInt(3, 13)
                val c = Random.nextInt(5, 25)
                MathProblem("$a × $b + $c = ?", a * b + c)
            }
            MathDifficulty.HARD -> {
                val a = Random.nextInt(11, 25)
                val b = Random.nextInt(6, 16)
                val c = Random.nextInt(12, 50)
                MathProblem("($a × $b) - $c = ?", a * b - c)
            }
            MathDifficulty.GENIUS -> {
                val a = Random.nextInt(14, 29)
                val b = Random.nextInt(11, 19)
                val c = Random.nextInt(25, 80)
                val d = Random.nextInt(10, 40)
                MathProblem("($a × $b) + $c - $d = ?", a * b + c - d)
            }
        }
    }

    fun generateTypingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }
}
