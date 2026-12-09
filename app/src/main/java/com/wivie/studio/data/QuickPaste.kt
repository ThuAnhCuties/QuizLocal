package com.wivie.studio.data

/**
 * Nhận diện văn bản dán vào (Đúng/Sai, Trắc nghiệm, Điền chỗ trống, Viết lại câu...).
 * CHƯA CÀI: chờ file bộ nhận diện của bạn rồi port sang đây.
 * Khi xong: đặt installed = true và trả về danh sách Question trong parse().
 */
object QuickPaste {
    const val installed = false
    fun parse(text: String): List<Question> = emptyList()
}
