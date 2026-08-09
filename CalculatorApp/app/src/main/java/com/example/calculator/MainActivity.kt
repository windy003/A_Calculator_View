package com.example.calculator

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

class MainActivity : AppCompatActivity() {

    private lateinit var tvExpression: TextView
    private lateinit var tvResult: TextView

    private var expression = StringBuilder()
    private var lastResult = ""
    private var isResultShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvExpression = findViewById(R.id.tv_expression)
        tvResult = findViewById(R.id.tv_result)

        setupButtons()
    }

    private fun setupButtons() {
        // 数字按钮
        val numberIds = mapOf(
            R.id.btn_0 to "0", R.id.btn_1 to "1", R.id.btn_2 to "2",
            R.id.btn_3 to "3", R.id.btn_4 to "4", R.id.btn_5 to "5",
            R.id.btn_6 to "6", R.id.btn_7 to "7", R.id.btn_8 to "8",
            R.id.btn_9 to "9"
        )
        numberIds.forEach { (id, value) ->
            findViewById<Button>(id).setOnClickListener { onNumberClick(value) }
        }

        // 运算符按钮
        val operatorIds = mapOf(
            R.id.btn_plus to "+", R.id.btn_minus to "-",
            R.id.btn_multiply to "×", R.id.btn_divide to "÷",
            R.id.btn_power to "^"
        )
        operatorIds.forEach { (id, value) ->
            findViewById<Button>(id).setOnClickListener { onOperatorClick(value) }
        }

        // 其他按钮
        findViewById<Button>(R.id.btn_dot).setOnClickListener { onDotClick() }
        findViewById<Button>(R.id.btn_clear).setOnClickListener { onClearClick() }
        findViewById<Button>(R.id.btn_backspace).setOnClickListener { onBackspaceClick() }
        findViewById<Button>(R.id.btn_equals).setOnClickListener { onEqualsClick() }
    }

    private fun onNumberClick(number: String) {
        if (isResultShown) {
            // 如果刚显示了结果，输入数字时开始新计算
            expression.clear()
            isResultShown = false
        }
        expression.append(number)
        updateDisplay()
    }

    private fun onOperatorClick(operator: String) {
        if (isResultShown) {
            // 在结果上继续运算
            expression.clear()
            expression.append(lastResult)
            isResultShown = false
        }
        if (expression.isEmpty()) {
            if (operator == "-") {
                expression.append(operator)
            }
            return
        }
        // 替换末尾的运算符
        val lastChar = expression.last()
        if (lastChar in listOf('+', '-', '×', '÷', '^')) {
            expression.deleteCharAt(expression.length - 1)
        }
        expression.append(operator)
        updateDisplay()
    }

    private fun onDotClick() {
        if (isResultShown) {
            expression.clear()
            expression.append("0")
            isResultShown = false
        }
        if (expression.isEmpty()) {
            expression.append("0.")
            updateDisplay()
            return
        }
        // 找到当前数字段，检查是否已有小数点
        val currentNumber = getCurrentNumber()
        if (!currentNumber.contains('.')) {
            expression.append('.')
            updateDisplay()
        }
    }

    private fun getCurrentNumber(): String {
        val str = expression.toString()
        val operators = listOf('+', '-', '×', '÷', '^')
        var start = str.length - 1
        while (start > 0 && str[start - 1] !in operators) {
            start--
        }
        // handle negative start
        return str.substring(start)
    }

    private fun onClearClick() {
        expression.clear()
        lastResult = ""
        isResultShown = false
        tvExpression.text = ""
        tvResult.text = "0"
    }

    private fun onBackspaceClick() {
        if (isResultShown) {
            expression.clear()
            expression.append(lastResult)
            isResultShown = false
        }
        if (expression.isNotEmpty()) {
            expression.deleteCharAt(expression.length - 1)
            updateDisplay()
        }
        if (expression.isEmpty()) {
            tvResult.text = "0"
        }
    }

    private fun onEqualsClick() {
        if (expression.isEmpty()) return
        val exprStr = expression.toString()
        val result = evaluate(exprStr)
        if (result != null) {
            tvExpression.text = exprStr + " ="
            lastResult = formatResult(result)
            tvResult.text = lastResult
            isResultShown = true
        } else {
            tvResult.text = "错误"
        }
    }

    private fun updateDisplay() {
        val exprStr = expression.toString()
        tvExpression.text = exprStr
        // 实时计算预览
        if (exprStr.isNotEmpty()) {
            val result = evaluate(exprStr)
            if (result != null) {
                tvResult.text = formatResult(result)
            }
        } else {
            tvResult.text = "0"
        }
    }

    private fun evaluate(expr: String): BigDecimal? {
        return try {
            val tokens = tokenize(expr) ?: return null
            calculate(tokens)
        } catch (e: Exception) {
            null
        }
    }

    private fun tokenize(expr: String): List<String>? {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    tokens.add(expr.substring(start, i))
                }
                c == '-' && (tokens.isEmpty() || tokens.last() in listOf("+", "-", "×", "÷", "^")) -> {
                    // 负号
                    val start = i
                    i++
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    if (i == start + 1) return null
                    tokens.add(expr.substring(start, i))
                }
                c in listOf('+', '-', '×', '÷', '^') -> {
                    tokens.add(c.toString())
                    i++
                }
                else -> return null
            }
        }
        return tokens
    }

    // 使用运算符优先级计算（先乘除后加减）
    private fun calculate(tokens: List<String>): BigDecimal? {
        if (tokens.isEmpty()) return null

        // 第一步：处理乘方（优先级最高，右结合）
        val step0Tokens = mutableListOf<String>()
        var pIdx = tokens.size - 1
        while (pIdx >= 0) {
            val token = tokens[pIdx]
            if (token == "^" && step0Tokens.isNotEmpty() && pIdx - 1 >= 0) {
                val base = tokens[pIdx - 1].toBigDecimalOrNull() ?: return null
                val exponent = step0Tokens.removeAt(0).toBigDecimalOrNull() ?: return null
                val result = power(base, exponent) ?: return null
                step0Tokens.add(0, result.toPlainString())
                pIdx -= 2
            } else {
                step0Tokens.add(0, token)
                pIdx--
            }
        }

        // 第二步：处理乘除
        val step1Tokens = mutableListOf<String>()
        var idx = 0
        while (idx < step0Tokens.size) {
            val token = step0Tokens[idx]
            if ((token == "×" || token == "÷") && step1Tokens.isNotEmpty() && idx + 1 < step0Tokens.size) {
                val left = step1Tokens.removeLast().toBigDecimalOrNull() ?: return null
                val right = step0Tokens[idx + 1].toBigDecimalOrNull() ?: return null
                val result = if (token == "×") {
                    left.multiply(right, MathContext(15))
                } else {
                    if (right.compareTo(BigDecimal.ZERO) == 0) return null // 除以零
                    left.divide(right, 15, RoundingMode.HALF_UP)
                }
                step1Tokens.add(result.toPlainString())
                idx += 2
            } else {
                step1Tokens.add(token)
                idx++
            }
        }

        // 第二步：处理加减
        var result = step1Tokens[0].toBigDecimalOrNull() ?: return null
        var i = 1
        while (i < step1Tokens.size) {
            val op = step1Tokens[i]
            val operand = step1Tokens.getOrNull(i + 1)?.toBigDecimalOrNull() ?: return null
            result = when (op) {
                "+" -> result.add(operand)
                "-" -> result.subtract(operand)
                else -> return null
            }
            i += 2
        }
        return result
    }

    // 计算 base 的 exponent 次方，支持负数和小数指数
    private fun power(base: BigDecimal, exponent: BigDecimal): BigDecimal? {
        return try {
            if (exponent.stripTrailingZeros().scale() <= 0) {
                // 整数指数：使用 BigDecimal 精确计算
                val expInt = exponent.toBigIntegerExact()
                if (expInt.abs() > BigInteger.valueOf(1_000)) return null
                val n = expInt.toInt()
                if (n >= 0) {
                    base.pow(n, MathContext(15))
                } else {
                    if (base.compareTo(BigDecimal.ZERO) == 0) return null
                    BigDecimal.ONE.divide(base.pow(-n, MathContext(15)), 15, RoundingMode.HALF_UP)
                }
            } else {
                // 小数指数：退化为 double 计算
                val d = Math.pow(base.toDouble(), exponent.toDouble())
                if (d.isNaN() || d.isInfinite()) return null
                BigDecimal(d, MathContext(15))
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun formatResult(value: BigDecimal): String {
        // 去掉多余的尾零，最多显示10位小数
        val stripped = value.stripTrailingZeros()
        return if (stripped.scale() <= 0) {
            // 整数
            stripped.toBigInteger().toString()
        } else {
            // 保留最多10位小数
            val rounded = value.setScale(minOf(stripped.scale(), 10), RoundingMode.HALF_UP)
            rounded.stripTrailingZeros().toPlainString()
        }
    }
}
