package com.zeroxapp.mynotes.data.model

import java.util.UUID

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val createdDate: Long = System.currentTimeMillis(),
    val modifiedDate: Long = System.currentTimeMillis(),
    val folder: String = "", // Default empty (All Notes)
    val isFavourite: Boolean = false,
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val tags: List<String> = emptyList(),
    val reminder: Long? = null,
    val checklist: List<ChecklistItem> = emptyList(),
    val drawingPath: String? = null, // Filename of raw strokes JSON under Drawings/
    val audioAttachments: List<AudioAttachment> = emptyList(),
    val imageAttachments: List<ImageAttachment> = emptyList(),
    val pdfAttachments: List<PdfAttachment> = emptyList(),
    val backgroundColor: String = "#1B1B1B"
)

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isChecked: Boolean = false,
    val indentation: Int = 0, // Indentation depth for nested checklists
    val order: Int = 0
)

data class DrawingData(
    val strokes: List<DrawingStroke> = emptyList()
)

data class DrawingStroke(
    val points: List<PointData>,
    val color: Int,
    val width: Float,
    val type: StrokeType = StrokeType.PEN
)

enum class StrokeType {
    PEN, PENCIL, MARKER, HIGHLIGHTER, ERASER
}

data class PointData(
    val x: Float,
    val y: Float
)

data class AudioAttachment(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String, // Filename inside Voice/ folder
    val durationMs: Long,
    val transcript: String? = null,
    val createdTime: Long = System.currentTimeMillis()
)

data class ImageAttachment(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String, // Filename inside Images/ folder
    val ocrText: String? = null,
    val createdTime: Long = System.currentTimeMillis()
)

data class PdfAttachment(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String, // Filename inside PDF/ folder
    val displayName: String,
    val createdTime: Long = System.currentTimeMillis()
)

data class Folder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#FF7E36",
    val iconName: String = "Folder"
)

data class Tag(
    val name: String,
    val colorHex: String = "#FF7E36"
)
