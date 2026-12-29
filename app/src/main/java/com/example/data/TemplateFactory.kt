package com.example.data

enum class TemplateId(
    val title: String,
    val subtitle: String,
    val type: DocType,
    val accentHex: String,
) {
    // Word templates
    WORD_BLANK("Blank Document", "Start with a clean A4 page", DocType.WORD, "#1B5EBF"),
    WORD_RESUME("Modern Resume", "Experience, skills & education", DocType.WORD, "#13458F"),
    WORD_LETTER("Business Letter", "Formal header & signature block", DocType.WORD, "#2563EB"),
    WORD_MEETING("Meeting Notes", "Agenda, key points & actions", DocType.WORD, "#0EA5E9"),

    // Excel templates
    EXCEL_BLANK("Blank Workbook", "Fresh grid with formula bar", DocType.EXCEL, "#147D44"),
    EXCEL_BUDGET("Monthly Budget", "Income, expenses & net balance", DocType.EXCEL, "#0F6D39"),
    EXCEL_SALES("Sales Tracker", "Revenue, qty & live totals", DocType.EXCEL, "#16A34A"),
    EXCEL_INVOICE("GST Invoice", "Itemized billing with tax", DocType.EXCEL, "#059669"),

    // PowerPoint templates
    PPT_BLANK("Blank Deck", "Start with a crisp title slide", DocType.PPT, "#D84A1B"),
    PPT_PITCH("Startup Pitch", "Problem, solution & metrics", DocType.PPT, "#C2410C"),
    PPT_REPORT("Project Review", "Executive navy status deck", DocType.PPT, "#1D4ED8"),
    PPT_STUDY("Study Slides", "Clean emerald lecture cards", DocType.PPT, "#147D44"),
}

object TemplateFactory {

    fun defaultTitle(template: TemplateId): String = when (template) {
        TemplateId.WORD_BLANK -> "Untitled Document"
        TemplateId.WORD_RESUME -> "My Resume"
        TemplateId.WORD_LETTER -> "Business Letter"
        TemplateId.WORD_MEETING -> "Team Sync Notes"
        TemplateId.EXCEL_BLANK -> "Untitled Workbook"
        TemplateId.EXCEL_BUDGET -> "Monthly Budget"
        TemplateId.EXCEL_SALES -> "Q4 Sales Tracker"
        TemplateId.EXCEL_INVOICE -> "Client Invoice"
        TemplateId.PPT_BLANK -> "Untitled Deck"
        TemplateId.PPT_PITCH -> "Pitch Deck"
        TemplateId.PPT_REPORT -> "Project Review"
        TemplateId.PPT_STUDY -> "Study Presentation"
    }

    fun buildWord(template: TemplateId): WordDocumentContent = when (template) {
        TemplateId.WORD_RESUME -> WordDocumentContent(
            listOf(
                WordBlock(type = WordBlockType.H1, text = "Randeep Singh", isBold = true, fontSizeSp = 26, colorHex = "#1B5EBF"),
                WordBlock(type = WordBlockType.BODY, text = "Senior Product Designer  |  randeep@example.com  |  New Delhi", fontSizeSp = 13, colorHex = "#475569"),
                WordBlock(type = WordBlockType.H2, text = "Summary", isBold = true, fontSizeSp = 18, colorHex = "#14161D"),
                WordBlock(type = WordBlockType.BODY, text = "Results-driven builder focused on clean mobile productivity tools and fast offline-first experiences."),
                WordBlock(type = WordBlockType.H2, text = "Experience", isBold = true, fontSizeSp = 18, colorHex = "#14161D"),
                WordBlock(type = WordBlockType.BULLET, text = "Led A1 Pro Suite mobile launch reaching 50K+ active users.", isBold = false),
                WordBlock(type = WordBlockType.BULLET, text = "Reduced document render latency by 42% on mid-range Android devices."),
                WordBlock(type = WordBlockType.H2, text = "Core Skills", isBold = true, fontSizeSp = 18, colorHex = "#14161D"),
                WordBlock(type = WordBlockType.BODY, text = "Kotlin, Jetpack Compose, UI Systems, Document Architecture, Strategy"),
            )
        )
        TemplateId.WORD_LETTER -> WordDocumentContent(
            listOf(
                WordBlock(type = WordBlockType.H1, text = "A1 Pro Enterprises", isBold = true, fontSizeSp = 22, colorHex = "#1B5EBF"),
                WordBlock(type = WordBlockType.BODY, text = "Date: 28 December 2026\nTo: Partner Relations Team", colorHex = "#475569", fontSizeSp = 13),
                WordBlock(type = WordBlockType.H2, text = "Subject: Partnership Proposal", isBold = true, fontSizeSp = 17),
                WordBlock(type = WordBlockType.BODY, text = "Dear Team,\n\nWe are excited to share our proposal for integrating A1 Pro documents, spreadsheets, and presentations into your upcoming workflow rollout."),
                WordBlock(type = WordBlockType.QUOTE, text = "Fast, reliable, and offline-ready office tools built for modern mobile teams.", isItalic = true, colorHex = "#1B5EBF"),
                WordBlock(type = WordBlockType.BODY, text = "Please let us know a convenient time to connect next week.\n\nWarm regards,\nA1 Pro Team"),
            )
        )
        TemplateId.WORD_MEETING -> WordDocumentContent(
            listOf(
                WordBlock(type = WordBlockType.H1, text = "Weekly Team Sync", isBold = true, fontSizeSp = 24, colorHex = "#1B5EBF"),
                WordBlock(type = WordBlockType.BODY, text = "Date: Monday, 10:30 AM   •   Owner: Operations", fontSizeSp = 13, colorHex = "#475569"),
                WordBlock(type = WordBlockType.H2, text = "Agenda", isBold = true, fontSizeSp = 18),
                WordBlock(type = WordBlockType.NUMBERED, text = "Review Q4 product milestones and customer feedback"),
                WordBlock(type = WordBlockType.NUMBERED, text = "Finalize release checklist for A1 Pro v1.0"),
                WordBlock(type = WordBlockType.NUMBERED, text = "Assign next sprint priorities"),
                WordBlock(type = WordBlockType.H2, text = "Action Items", isBold = true, fontSizeSp = 18),
                WordBlock(type = WordBlockType.BULLET, text = "Share updated pitch deck PDF before Friday"),
                WordBlock(type = WordBlockType.BULLET, text = "Audit monthly budget sheet in A1 XLS"),
            )
        )
        else -> WordDocumentContent(
            listOf(
                WordBlock(type = WordBlockType.H1, text = "", isBold = true, fontSizeSp = 24),
                WordBlock(type = WordBlockType.BODY, text = ""),
            )
        )
    }

    fun buildExcel(template: TemplateId): ExcelWorkbookContent = when (template) {
        TemplateId.EXCEL_BUDGET -> {
            val cells = linkedMapOf(
                "A1" to ExcelCell("Category", isBold = true, bgColorHex = "#E8F6EE"),
                "B1" to ExcelCell("Budget", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "C1" to ExcelCell("Spent", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "D1" to ExcelCell("Remaining", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "A2" to ExcelCell("Housing"),
                "B2" to ExcelCell("18000", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C2" to ExcelCell("18000", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D2" to ExcelCell("=B2-C2", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A3" to ExcelCell("Groceries"),
                "B3" to ExcelCell("8500", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C3" to ExcelCell("6420", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D3" to ExcelCell("=B3-C3", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A4" to ExcelCell("Transport"),
                "B4" to ExcelCell("3500", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C4" to ExcelCell("2900", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D4" to ExcelCell("=B4-C4", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A5" to ExcelCell("Utilities"),
                "B5" to ExcelCell("2500", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C5" to ExcelCell("2150", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D5" to ExcelCell("=B5-C5", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A6" to ExcelCell("Savings"),
                "B6" to ExcelCell("12000", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C6" to ExcelCell("12000", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D6" to ExcelCell("=B6-C6", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A8" to ExcelCell("TOTAL", isBold = true, bgColorHex = "#D8F0E2"),
                "B8" to ExcelCell("=SUM(B2:B6)", isBold = true, format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT, bgColorHex = "#D8F0E2"),
                "C8" to ExcelCell("=SUM(C2:C6)", isBold = true, format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT, bgColorHex = "#D8F0E2"),
                "D8" to ExcelCell("=SUM(D2:D6)", isBold = true, format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT, bgColorHex = "#D8F0E2"),
            )
            ExcelWorkbookContent(listOf(ExcelSheet(name = "Budget", rowCount = 20, colCount = 8, cells = cells)))
        }
        TemplateId.EXCEL_SALES -> {
            val cells = linkedMapOf(
                "A1" to ExcelCell("Product", isBold = true, bgColorHex = "#E8F6EE"),
                "B1" to ExcelCell("Qty", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "C1" to ExcelCell("Unit Price", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "D1" to ExcelCell("Revenue", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "A2" to ExcelCell("A1 Pro License"),
                "B2" to ExcelCell("42", align = TextAlignMode.RIGHT),
                "C2" to ExcelCell("499", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D2" to ExcelCell("=B2*C2", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A3" to ExcelCell("Team Pack"),
                "B3" to ExcelCell("15", align = TextAlignMode.RIGHT),
                "C3" to ExcelCell("1499", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D3" to ExcelCell("=B3*C3", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A4" to ExcelCell("Enterprise"),
                "B4" to ExcelCell("4", align = TextAlignMode.RIGHT),
                "C4" to ExcelCell("6500", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D4" to ExcelCell("=B4*C4", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A6" to ExcelCell("Total Revenue", isBold = true, bgColorHex = "#D8F0E2"),
                "B6" to ExcelCell("=SUM(B2:B4)", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#D8F0E2"),
                "C6" to ExcelCell("AVG", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#D8F0E2"),
                "D6" to ExcelCell("=SUM(D2:D4)", isBold = true, format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT, bgColorHex = "#D8F0E2"),
                "A7" to ExcelCell("Average Order", isBold = true),
                "D7" to ExcelCell("=AVG(D2:D4)", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
            )
            ExcelWorkbookContent(listOf(ExcelSheet(name = "Q4 Sales", rowCount = 20, colCount = 8, cells = cells)))
        }
        TemplateId.EXCEL_INVOICE -> {
            val cells = linkedMapOf(
                "A1" to ExcelCell("Item", isBold = true, bgColorHex = "#E8F6EE"),
                "B1" to ExcelCell("Qty", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "C1" to ExcelCell("Rate", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "D1" to ExcelCell("Amount", isBold = true, align = TextAlignMode.RIGHT, bgColorHex = "#E8F6EE"),
                "A2" to ExcelCell("UI Design"),
                "B2" to ExcelCell("10", align = TextAlignMode.RIGHT),
                "C2" to ExcelCell("1500", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D2" to ExcelCell("=B2*C2", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "A3" to ExcelCell("Android Build"),
                "B3" to ExcelCell("1", align = TextAlignMode.RIGHT),
                "C3" to ExcelCell("25000", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "D3" to ExcelCell("=B3*C3", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C5" to ExcelCell("Subtotal", isBold = true, align = TextAlignMode.RIGHT),
                "D5" to ExcelCell("=SUM(D2:D3)", isBold = true, format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C6" to ExcelCell("GST 18%", isBold = true, align = TextAlignMode.RIGHT),
                "D6" to ExcelCell("=D5*0.18", format = CellNumberFormat.CURRENCY_INR, align = TextAlignMode.RIGHT),
                "C7" to ExcelCell("Grand Total", isBold = true, bgColorHex = "#D8F0E2", align = TextAlignMode.RIGHT),
                "D7" to ExcelCell("=D5+D6", isBold = true, format = CellNumberFormat.CURRENCY_INR, bgColorHex = "#D8F0E2", align = TextAlignMode.RIGHT),
            )
            ExcelWorkbookContent(listOf(ExcelSheet(name = "Invoice", rowCount = 20, colCount = 8, cells = cells)))
        }
        else -> ExcelWorkbookContent(listOf(ExcelSheet(name = "Sheet1", rowCount = 20, colCount = 8)))
    }

    fun buildPpt(template: TemplateId): PptPresentationContent = when (template) {
        TemplateId.PPT_PITCH -> PptPresentationContent(
            themeId = "orange",
            slides = listOf(
                PptSlide(layout = SlideLayout.TITLE, title = "A1 Pro Suite", subtitle = "All-in-One Mobile Office for Everyone", notes = "Welcome investors and introduce the A1 Pro vision."),
                PptSlide(layout = SlideLayout.BULLETS, title = "The Problem", subtitle = "Mobile office work is still fragmented", body = "Users juggle 4 heavy apps for PDF, Word, Excel & Slides\nSlow startup times on everyday Android phones\nComplex cloud sign-ins block quick local edits"),
                PptSlide(layout = SlideLayout.STAT, title = "3x Faster", subtitle = "Open, edit, and export DOCX, XLSX, PPTX & PDF in one unified A1 Pro studio."),
                PptSlide(layout = SlideLayout.TWO_COLUMN, title = "One Unified Ecosystem", body = "A1 DOC\nRich blocks & PDF export\n\nA1 XLS\nLive formulas & sheets", rightBody = "A1 PPT\n16:9 decks & Present mode\n\nA1 PDF\nFast reader & converter"),
                PptSlide(layout = SlideLayout.QUOTE, title = "Simplicity is the ultimate productivity superpower.", subtitle = "— A1 Pro Design Team"),
            )
        )
        TemplateId.PPT_REPORT -> PptPresentationContent(
            themeId = "navy",
            slides = listOf(
                PptSlide(layout = SlideLayout.TITLE, title = "Q4 Project Review", subtitle = "Executive Status Update  •  A1 Pro"),
                PptSlide(layout = SlideLayout.BULLETS, title = "Key Wins", body = "Shipped unified DOC, XLS & PPT engines\nZero-bloat pure Kotlin OOXML export\nLive formula engine with 8 core functions"),
                PptSlide(layout = SlideLayout.STAT, title = "98.4%", subtitle = "On-time sprint milestone completion across core mobile modules."),
            )
        )
        TemplateId.PPT_STUDY -> PptPresentationContent(
            themeId = "emerald",
            slides = listOf(
                PptSlide(layout = SlideLayout.TITLE, title = "Module 01: Foundations", subtitle = "Quick Study Slides  •  A1 PPT"),
                PptSlide(layout = SlideLayout.BULLETS, title = "Key Concepts", body = "Understand the core objective first\nSummarize ideas into 3-5 crisp bullets\nUse speaker notes for extra detail"),
            )
        )
        else -> PptPresentationContent(
            themeId = "crimson",
            slides = listOf(
                PptSlide(layout = SlideLayout.TITLE, title = "Untitled Presentation", subtitle = "Tap to edit subtitle"),
            )
        )
    }
}
