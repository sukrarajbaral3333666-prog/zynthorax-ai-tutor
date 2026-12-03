package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

enum class SampleStudyPhotoType(
    val title: String,
    val subtitle: String,
    val subjectId: String,
    val iconEmoji: String,
    val isSelfie: Boolean = false
) {
    STUDENT_SELFIE_DESK(
        title = "My Student Photo (Study Desk)",
        subtitle = "Real student portrait at study desk with notebooks & notes",
        subjectId = "profile",
        iconEmoji = "🧑‍🎓",
        isSelfie = true
    ),
    STUDENT_SELFIE_LIBRARY(
        title = "My Student Photo (Library)",
        subtitle = "Portrait with academic books, study planner & warm light",
        subjectId = "profile",
        iconEmoji = "📚",
        isSelfie = true
    ),
    STUDENT_SELFIE_CAMPUS(
        title = "My Student Photo (Campus & Classroom)",
        subtitle = "Student portrait with backpack & lecture notebooks",
        subjectId = "profile",
        iconEmoji = "🎒",
        isSelfie = true
    ),
    QUADRATIC_MATH(
        title = "Quadratic Equations & Roots",
        subtitle = "Textbook page with formulas, discriminant & examples",
        subjectId = "math",
        iconEmoji = "📐"
    ),
    NEWTON_PHYSICS(
        title = "Newton's Laws & Dynamics",
        subtitle = "Physics page with force diagrams & acceleration",
        subjectId = "physics",
        iconEmoji = "⚡"
    ),
    CELL_BIOLOGY(
        title = "Cell Organelles & Mitochondria",
        subtitle = "Biology diagram with ATP synthesis & membrane structure",
        subjectId = "biology",
        iconEmoji = "🧬"
    ),
    CHEMISTRY_REACTIONS(
        title = "Chemical Bonding & Periodic Trends",
        subtitle = "Chemistry page with ionic/covalent bonds & formulas",
        subjectId = "chemistry",
        iconEmoji = "🧪"
    )
}

object SamplePhotoUtil {

    fun generateSampleTextbookPhoto(context: Context, type: SampleStudyPhotoType): Uri {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (type.isSelfie) {
            drawStudentSelfie(canvas, width, height, type)
        } else {
            // 1. Crisp Textbook Paper Background
            canvas.drawColor(Color.rgb(252, 252, 250))

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Subtle textbook header bar
            paint.color = Color.rgb(240, 243, 248)
            canvas.drawRect(0f, 0f, width.toFloat(), 110f, paint)

            // Chapter header text
            paint.color = Color.rgb(70, 80, 95)
            paint.textSize = 28f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            canvas.drawText("STANDARD CURRICULUM • CHAPTER REFERENCE", 60f, 65f, paint)

            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("PAGE 142", (width - 60).toFloat(), 65f, paint)
            paint.textAlign = Paint.Align.LEFT

            // Book title underline
            paint.color = Color.rgb(59, 130, 246)
            paint.strokeWidth = 4f
            canvas.drawLine(60f, 110f, (width - 60).toFloat(), 110f, paint)

            // Main Topic Title
            paint.color = Color.rgb(30, 41, 59)
            paint.textSize = 46f
            paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            canvas.drawText(type.title, 60f, 185f, paint)

            paint.textSize = 24f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            paint.color = Color.rgb(100, 116, 139)
            canvas.drawText("Section 4.2 • Core Pedagogical Principles & Solved Illustrations", 60f, 225f, paint)

            when (type) {
                SampleStudyPhotoType.QUADRATIC_MATH -> drawQuadraticPage(canvas, width, height)
                SampleStudyPhotoType.NEWTON_PHYSICS -> drawNewtonPage(canvas, width, height)
                SampleStudyPhotoType.CELL_BIOLOGY -> drawBiologyPage(canvas, width, height)
                SampleStudyPhotoType.CHEMISTRY_REACTIONS -> drawChemistryPage(canvas, width, height)
                else -> {}
            }
        }

        // Save to cache
        val cacheFile = File(context.cacheDir, "sample_study_${type.name.lowercase()}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(cacheFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        return Uri.fromFile(cacheFile)
    }

    private fun drawStudentSelfie(canvas: Canvas, width: Int, height: Int, type: SampleStudyPhotoType) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Warm portrait background gradient
        val bgColorTop = when (type) {
            SampleStudyPhotoType.STUDENT_SELFIE_DESK -> Color.rgb(235, 240, 250) // Soft daylight
            SampleStudyPhotoType.STUDENT_SELFIE_LIBRARY -> Color.rgb(250, 240, 230) // Warm library wood
            else -> Color.rgb(240, 248, 245) // Campus ambient
        }
        val bgColorBottom = when (type) {
            SampleStudyPhotoType.STUDENT_SELFIE_DESK -> Color.rgb(200, 215, 235)
            SampleStudyPhotoType.STUDENT_SELFIE_LIBRARY -> Color.rgb(230, 210, 190)
            else -> Color.rgb(215, 235, 225)
        }

        // Background
        paint.color = bgColorTop
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // Soft bokeh / background circles
        paint.color = bgColorBottom
        canvas.drawCircle(200f, 300f, 180f, paint)
        canvas.drawCircle((width - 250).toFloat(), 400f, 220f, paint)
        canvas.drawCircle(540f, 200f, 150f, paint)

        // Bookshelf / Window lines in background
        paint.color = Color.argb(40, 0, 0, 0)
        paint.strokeWidth = 3f
        canvas.drawLine(100f, 150f, 100f, 700f, paint)
        canvas.drawLine(250f, 120f, 250f, 700f, paint)
        canvas.drawLine((width - 150).toFloat(), 150f, (width - 150).toFloat(), 700f, paint)

        // 2. Study Desk Surface at the bottom
        val deskTopY = 1000f
        paint.color = Color.rgb(215, 180, 140) // Wood desk
        canvas.drawRect(0f, deskTopY, width.toFloat(), height.toFloat(), paint)

        paint.color = Color.rgb(180, 145, 110)
        paint.strokeWidth = 4f
        canvas.drawLine(0f, deskTopY, width.toFloat(), deskTopY, paint)

        // Open study notebook on the desk
        paint.color = Color.WHITE
        val notebookRect = RectF(120f, 1060f, 480f, 1360f)
        canvas.drawRoundRect(notebookRect, 12f, 12f, paint)
        paint.color = Color.rgb(203, 213, 225)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRoundRect(notebookRect, 12f, 12f, paint)
        paint.style = Paint.Style.FILL

        // Notebook lines and math formulas
        paint.color = Color.rgb(59, 130, 246)
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("Study Notes: ax² + bx + c = 0", 140f, 1120f, paint)
        paint.textSize = 18f
        paint.color = Color.rgb(71, 85, 105)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("x = (-b ± √(b² - 4ac)) / (2a)", 140f, 1160f, paint)
        canvas.drawText("Physics: F = m·a | Optics: v = f·λ", 140f, 1200f, paint)
        canvas.drawText("Summary completed for exam prep ✓", 140f, 1240f, paint)

        // Pen next to notebook
        paint.color = Color.rgb(37, 99, 235)
        canvas.drawRoundRect(RectF(495f, 1100f, 515f, 1320f), 8f, 8f, paint)

        // Study Mug / Cup
        paint.color = Color.rgb(239, 68, 68)
        canvas.drawRoundRect(RectF((width - 320).toFloat(), 1100f, (width - 200).toFloat(), 1260f), 16f, 16f, paint)
        paint.color = Color.WHITE
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("STUDY", (width - 300).toFloat(), 1180f, paint)

        // 3. Central Student Portrait (Realistic Student Selfie Silhouette & Portrait)
        val centerX = 540f
        val headY = 480f

        // Shoulders / Hoodie
        val hoodiePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        hoodiePaint.color = when (type) {
            SampleStudyPhotoType.STUDENT_SELFIE_DESK -> Color.rgb(30, 58, 138) // Deep Blue Hoodie
            SampleStudyPhotoType.STUDENT_SELFIE_LIBRARY -> Color.rgb(20, 83, 45) // Forest Green Sweater
            else -> Color.rgb(88, 28, 135) // Purple College Hoodie
        }
        val hoodiePath = Path()
        hoodiePath.moveTo(220f, deskTopY + 80f)
        hoodiePath.quadTo(centerX, 680f, (width - 220).toFloat(), deskTopY + 80f)
        hoodiePath.lineTo((width - 150).toFloat(), height.toFloat())
        hoodiePath.lineTo(150f, height.toFloat())
        hoodiePath.close()
        canvas.drawPath(hoodiePath, hoodiePaint)

        // Shirt Collar / V-neck
        paint.color = Color.WHITE
        val collarPath = Path()
        collarPath.moveTo(centerX - 60f, 720f)
        collarPath.lineTo(centerX, 780f)
        collarPath.lineTo(centerX + 60f, 720f)
        collarPath.close()
        canvas.drawPath(collarPath, paint)

        // Neck
        paint.color = Color.rgb(240, 195, 165) // Natural skin tone
        canvas.drawRect(centerX - 50f, 620f, centerX + 50f, 740f, paint)

        // Face Oval
        paint.color = Color.rgb(245, 205, 175)
        canvas.drawOval(RectF(centerX - 130f, headY - 160f, centerX + 130f, headY + 170f), paint)

        // Hair
        paint.color = Color.rgb(45, 30, 20) // Dark brown / black styled hair
        val hairPath = Path()
        hairPath.moveTo(centerX - 145f, headY)
        hairPath.quadTo(centerX - 150f, headY - 210f, centerX, headY - 220f)
        hairPath.quadTo(centerX + 150f, headY - 210f, centerX + 145f, headY)
        hairPath.quadTo(centerX + 130f, headY - 140f, centerX + 60f, headY - 140f)
        hairPath.quadTo(centerX, headY - 110f, centerX - 60f, headY - 140f)
        hairPath.quadTo(centerX - 130f, headY - 140f, centerX - 145f, headY)
        hairPath.close()
        canvas.drawPath(hairPath, paint)

        // Eyebrows
        paint.color = Color.rgb(60, 40, 30)
        paint.strokeWidth = 6f
        paint.style = Paint.Style.STROKE
        canvas.drawLine(centerX - 80f, headY - 50f, centerX - 30f, headY - 55f, paint)
        canvas.drawLine(centerX + 30f, headY - 55f, centerX + 80f, headY - 50f, paint)

        // Eyes (Friendly, attentive gaze)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawOval(RectF(centerX - 75f, headY - 35f, centerX - 35f, headY - 10f), paint)
        canvas.drawOval(RectF(centerX + 35f, headY - 35f, centerX + 75f, headY - 10f), paint)

        paint.color = Color.rgb(50, 40, 35) // Pupil
        canvas.drawCircle(centerX - 55f, headY - 22f, 12f, paint)
        canvas.drawCircle(centerX + 55f, headY - 22f, 12f, paint)

        paint.color = Color.WHITE // Catchlight
        canvas.drawCircle(centerX - 58f, headY - 25f, 4f, paint)
        canvas.drawCircle(centerX + 52f, headY - 25f, 4f, paint)

        // Glasses (Modern study frame)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = Color.rgb(30, 41, 59)
        canvas.drawRoundRect(RectF(centerX - 90f, headY - 45f, centerX - 20f, headY), 10f, 10f, paint)
        canvas.drawRoundRect(RectF(centerX + 20f, headY - 45f, centerX + 90f, headY), 10f, 10f, paint)
        canvas.drawLine(centerX - 20f, headY - 25f, centerX + 20f, headY - 25f, paint) // Bridge
        paint.style = Paint.Style.FILL

        // Nose
        paint.color = Color.rgb(215, 175, 145)
        canvas.drawRoundRect(RectF(centerX - 10f, headY, centerX + 10f, headY + 50f), 6f, 6f, paint)

        // Friendly Smile
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.color = Color.rgb(180, 80, 70)
        val smilePath = Path()
        smilePath.moveTo(centerX - 50f, headY + 90f)
        smilePath.quadTo(centerX, headY + 130f, centerX + 50f, headY + 90f)
        canvas.drawPath(smilePath, paint)
        paint.style = Paint.Style.FILL

        // 4. Verification Watermark Banner (Looks like real camera portrait snapshot)
        val bannerRect = RectF(60f, 60f, 420f, 125f)
        paint.color = Color.argb(190, 15, 23, 42)
        canvas.drawRoundRect(bannerRect, 30f, 30f, paint)

        paint.color = Color.WHITE
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("🧑‍🎓 Student Portrait", 85f, 102f, paint)

        // Bottom camera watermark
        val watermarkRect = RectF(60f, (height - 90).toFloat(), (width - 60).toFloat(), (height - 35).toFloat())
        paint.color = Color.argb(170, 15, 23, 42)
        canvas.drawRoundRect(watermarkRect, 20f, 20f, paint)

        paint.color = Color.WHITE
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("📷 Zynthorax Live Selfie • Verified Student Photo", 80f, (height - 54).toFloat(), paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("HD 1080p", (width - 80).toFloat(), (height - 54).toFloat(), paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawQuadraticPage(canvas: Canvas, width: Int, height: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Definition Card Box
        paint.color = Color.rgb(243, 246, 253)
        val boxRect = RectF(60f, 260f, (width - 60).toFloat(), 480f)
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)

        paint.color = Color.rgb(37, 99, 235)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(30, 58, 138)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("THEOREM 4.1: THE QUADRATIC FORMULA", 90f, 310f, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("For any standard quadratic equation ax² + bx + c = 0 (where a ≠ 0):", 90f, 355f, paint)

        // Large Formula
        paint.textSize = 40f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.color = Color.rgb(29, 78, 216)
        canvas.drawText("x = (-b ± √(b² - 4ac)) / (2a)", 160f, 420f, paint)

        // Discriminant explanation
        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawText("Discriminant Δ = b² - 4ac determines root nature:", 60f, 530f, paint)
        canvas.drawText("• If Δ > 0: Two distinct real roots", 90f, 570f, paint)
        canvas.drawText("• If Δ = 0: Exactly one repeated real root: x = -b / (2a)", 90f, 605f, paint)
        canvas.drawText("• If Δ < 0: Two complex conjugate roots with imaginary unit i", 90f, 640f, paint)

        // Diagram: Parabola
        paint.color = Color.rgb(248, 250, 252)
        val graphRect = RectF(60f, 675f, (width - 60).toFloat(), 950f)
        canvas.drawRoundRect(graphRect, 14f, 14f, paint)
        paint.color = Color.rgb(203, 213, 225)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRoundRect(graphRect, 14f, 14f, paint)
        paint.style = Paint.Style.FILL

        // Axes
        paint.color = Color.rgb(148, 163, 184)
        paint.strokeWidth = 2.5f
        canvas.drawLine(120f, 850f, (width - 120).toFloat(), 850f, paint) // X axis
        canvas.drawLine(540f, 700f, 540f, 920f, paint) // Y axis

        // Parabola curve
        val path = Path()
        paint.color = Color.rgb(225, 29, 72)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        path.moveTo(240f, 720f)
        path.quadTo(540f, 940f, 840f, 720f)
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("f(x) = ax² + bx + c (Parabola Vertex & X-Intercept Roots)", 180f, 725f, paint)

        // Solved Example Problem
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("ILLUSTRATIVE PROBLEM 4.3:", 60f, 1000f, paint)

        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("Solve: 2x² - 7x + 3 = 0", 60f, 1045f, paint)
        canvas.drawText("Step 1: Identify coefficients: a = 2, b = -7, c = 3", 90f, 1090f, paint)
        canvas.drawText("Step 2: Compute discriminant: Δ = (-7)² - 4(2)(3) = 49 - 24 = 25", 90f, 1135f, paint)
        canvas.drawText("Step 3: Apply formula: x = (7 ± √25) / 4 = (7 ± 5) / 4", 90f, 1180f, paint)

        paint.color = Color.rgb(21, 128, 61)
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("Therefore: x₁ = 12/4 = 3, and x₂ = 2/4 = 1/2.", 90f, 1230f, paint)

        paint.color = Color.rgb(100, 116, 139)
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        canvas.drawText("Ask Zynthorax AI Tutor: Check your solution or request alternative factoring methods.", 60f, 1320f, paint)
    }

    private fun drawNewtonPage(canvas: Canvas, width: Int, height: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.rgb(240, 253, 244)
        val boxRect = RectF(60f, 260f, (width - 60).toFloat(), 480f)
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.color = Color.rgb(22, 163, 74)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(20, 83, 45)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("LAW OF ACCELERATION: NEWTON'S SECOND LAW", 90f, 310f, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("The net force applied to a body is equal to the time rate of change of momentum:", 90f, 355f, paint)

        paint.textSize = 44f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.color = Color.rgb(22, 101, 52)
        canvas.drawText("F_net = m · a   (Force = mass × acceleration)", 160f, 425f, paint)

        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawText("SI Units: Force in Newtons (N = kg·m/s²), mass in kg, acceleration in m/s².", 60f, 530f, paint)

        // Free Body Diagram Box
        paint.color = Color.rgb(248, 250, 252)
        val graphRect = RectF(60f, 580f, (width - 60).toFloat(), 880f)
        canvas.drawRoundRect(graphRect, 14f, 14f, paint)
        paint.color = Color.rgb(203, 213, 225)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRoundRect(graphRect, 14f, 14f, paint)
        paint.style = Paint.Style.FILL

        // Free body diagram block
        paint.color = Color.rgb(59, 130, 246)
        canvas.drawRect(440f, 680f, 640f, 800f, paint)
        paint.color = Color.WHITE
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("m = 5 kg", 485f, 750f, paint)

        // Normal Force vector (up)
        paint.color = Color.rgb(16, 185, 129)
        paint.strokeWidth = 4f
        canvas.drawLine(540f, 680f, 540f, 600f, paint)
        canvas.drawText("F_N (Normal)", 555f, 620f, paint)

        // Gravity vector (down)
        paint.color = Color.rgb(239, 68, 68)
        canvas.drawLine(540f, 800f, 540f, 880f, paint)
        canvas.drawText("F_g = mg", 555f, 865f, paint)

        // Applied force vector (right)
        paint.color = Color.rgb(245, 158, 11)
        canvas.drawLine(640f, 740f, 760f, 740f, paint)
        canvas.drawText("F_applied = 25 N", 770f, 748f, paint)

        // Friction vector (left)
        paint.color = Color.rgb(107, 114, 128)
        canvas.drawLine(440f, 740f, 350f, 740f, paint)
        canvas.drawText("f_friction = 5 N", 170f, 748f, paint)

        // Calculation
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("EQUATION OF MOTION:", 60f, 930f, paint)

        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("Net horizontal force: F_net = F_applied - f = 25 N - 5 N = 20 N", 90f, 980f, paint)
        canvas.drawText("Acceleration: a = F_net / m = 20 N / 5 kg = 4.0 m/s²", 90f, 1025f, paint)

        paint.color = Color.rgb(21, 128, 61)
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("Result: The object accelerates to the right at 4.0 m/s².", 90f, 1075f, paint)
    }

    private fun drawBiologyPage(canvas: Canvas, width: Int, height: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.rgb(254, 243, 199)
        val boxRect = RectF(60f, 260f, (width - 60).toFloat(), 480f)
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.color = Color.rgb(217, 119, 6)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(146, 64, 14)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("CELLULAR RESPIRATION & THE MITOCHONDRION", 90f, 310f, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("Known as the 'Powerhouse of the Cell' — synthesizes cellular ATP currency:", 90f, 355f, paint)

        paint.textSize = 34f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.color = Color.rgb(180, 83, 9)
        canvas.drawText("C₆H₁₂O₆ + 6O₂ → 6CO₂ + 6H₂O + ~36-38 ATP", 120f, 425f, paint)

        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawText("Key Structural Components:", 60f, 530f, paint)
        canvas.drawText("1. Outer Membrane: Porous to small metabolites and ions.", 90f, 575f, paint)
        canvas.drawText("2. Inner Membrane & Cristae: Folded surface hosting ATP synthase complexes.", 90f, 615f, paint)
        canvas.drawText("3. Matrix: Aqueous compartment housing Krebs / Citric Acid Cycle enzymes.", 90f, 655f, paint)
        canvas.drawText("4. Mitochondrial DNA (mtDNA): Self-replicating circular maternal genome.", 90f, 695f, paint)

        // Diagram oval
        paint.color = Color.rgb(254, 249, 195)
        val ovalRect = RectF(240f, 740f, (width - 240).toFloat(), 1020f)
        canvas.drawRoundRect(ovalRect, 140f, 140f, paint)
        paint.color = Color.rgb(217, 119, 6)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        canvas.drawRoundRect(ovalRect, 140f, 140f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(180, 83, 9)
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Mitochondrial Matrix & Cristae Folds", 300f, 885f, paint)

        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("Aerobic stages: Glycolysis (Cytoplasm) → Krebs Cycle → Oxidative Phosphorylation", 60f, 1080f, paint)
    }

    private fun drawChemistryPage(canvas: Canvas, width: Int, height: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.rgb(245, 243, 255)
        val boxRect = RectF(60f, 260f, (width - 60).toFloat(), 480f)
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.color = Color.rgb(124, 58, 237)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRoundRect(boxRect, 16f, 16f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(91, 33, 182)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("CHEMICAL BONDING & VALENCE SHELL THEORY", 90f, 310f, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        canvas.drawText("Electronegativity differential (ΔEN) determines bond polarity:", 90f, 355f, paint)

        paint.textSize = 34f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.color = Color.rgb(109, 40, 217)
        canvas.drawText("ΔEN > 1.7: Ionic  •  0.4 ≤ ΔEN ≤ 1.7: Polar Covalent  •  < 0.4: Nonpolar", 80f, 425f, paint)

        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = Color.rgb(51, 65, 85)
        canvas.drawText("Periodic Trends across Period (Left to Right):", 60f, 530f, paint)
        canvas.drawText("• Atomic Radius decreases due to increasing effective nuclear charge Z_eff", 90f, 575f, paint)
        canvas.drawText("• Ionization Energy increases as electrons are held tighter", 90f, 615f, paint)
        canvas.drawText("• Electronegativity increases reaching peak at Fluorine (3.98 Pauling)", 90f, 655f, paint)

        // Solved reaction
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("BALANCED REACTION ILLUSTRATION:", 60f, 730f, paint)

        paint.textSize = 32f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.color = Color.rgb(124, 58, 237)
        canvas.drawText("2 H₂ (g) + O₂ (g) → 2 H₂O (l)  +  ΔH = -572 kJ", 90f, 790f, paint)
    }
}
