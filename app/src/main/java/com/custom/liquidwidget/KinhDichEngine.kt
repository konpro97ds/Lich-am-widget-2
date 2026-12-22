package com.custom.liquidwidget

import kotlin.math.abs

/**
 * Bộ luận giải Bát Tự (Tứ Trụ) · Trạch Nhật (Hoàng Đạo / 12 Trực) · Kinh Dịch (64 Quẻ + Hào động + Quẻ Biến)
 * hỗ trợ xem ngày tốt/xấu, việc nên làm, việc cần kiêng kỵ theo thông tin Bát Tự cá nhân và câu hỏi cụ thể.
 */
object KinhDichEngine {

    enum class Element(val viName: String, val colorHint: String) {
        MOC("Mộc", "Xanh lá"),
        HOA("Hỏa", "Đỏ / Cam"),
        THO("Thổ", "Vàng / Nâu"),
        KIM("Kim", "Trắng / Bạc"),
        THUY("Thủy", "Xanh dương / Đen")
    }

    data class BirthProfile(
        val day: Int,
        val month: Int,
        val year: Int,
        val hourIndex: Int, // 0=Tý(23-1h), 1=Sửu(1-3h), ..., 11=Hợi(21-23h)
        val isLunar: Boolean,
        val isMale: Boolean
    )

    data class Pillar(val canIdx: Int, val chiIdx: Int) {
        val text: String get() = "${CAN[canIdx]} ${CHI[chiIdx]}"
        val canElement: Element get() = CAN_ELEMENT[canIdx]
        val chiElement: Element get() = CHI_ELEMENT[chiIdx]
        val napAm: String get() = napAmOf(canIdx, chiIdx)
    }

    data class BaTuSummary(
        val solarDateLabel: String,
        val lunarDateLabel: String,
        val yearPillar: Pillar,
        val monthPillar: Pillar,
        val dayPillar: Pillar,
        val hourPillar: Pillar,
        val elementCounts: Map<Element, Int>,
        val strongElements: List<Element>,
        val weakElements: List<Element>,
        val usefulElement: Element,
        val menhNapAm: String,
        val menhElement: Element
    )

    data class Hexagram(
        val number: Int,
        val hanName: String,
        val pureName: String,
        val upperTrigram: Int, // 1=Càn .. 8=Khôn
        val lowerTrigram: Int,
        val summary: String,
        val adviceGood: String,
        val adviceAvoid: String
    )

    data class DayDetails(
        val canChiDay: String,
        val canChiMonth: String,
        val canChiYear: String,
        val napAm: String,
        val dayElement: Element,
        val starName: String,
        val isHoangDao: Boolean,
        val trucName: String,
        val trucGood: Boolean,
        val hoangDaoHours: List<String>,
        val conflictAges: String,
        val dayGoodFor: List<String>,
        val dayAvoidFor: List<String>
    )

    data class ConsultationResult(
        val dayDetails: DayDetails,
        val baTu: BaTuSummary,
        val mainHexagram: Hexagram,
        val changedHexagram: Hexagram,
        val movingLine: Int, // 1..6
        val theTrigramName: String,
        val dungTrigramName: String,
        val theDungRelation: String,
        val baTuCompatibility: String,
        val scorePct: Int,
        val verdictTitle: String,
        val mainReading: String,
        val goodActions: List<String>,
        val avoidActions: List<String>,
        val luckyTips: String
    )

    val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")
    val HOUR_LABELS = arrayOf(
        "Giờ Tý (23h–01h)", "Giờ Sửu (01h–03h)", "Giờ Dần (03h–05h)", "Giờ Mão (05h–07h)",
        "Giờ Thìn (07h–09h)", "Giờ Tỵ (09h–11h)", "Giờ Ngọ (11h–13h)", "Giờ Mùi (13h–15h)",
        "Giờ Thân (15h–17h)", "Giờ Dậu (17h–19h)", "Giờ Tuất (19h–21h)", "Giờ Hợi (21h–23h)"
    )

    private val CAN_ELEMENT = arrayOf(
        Element.MOC, Element.MOC, Element.HOA, Element.HOA, Element.THO,
        Element.THO, Element.KIM, Element.KIM, Element.THUY, Element.THUY
    )
    private val CHI_ELEMENT = arrayOf(
        Element.THUY, Element.THO, Element.MOC, Element.MOC, Element.THO, Element.HOA,
        Element.HOA, Element.THO, Element.KIM, Element.KIM, Element.THO, Element.THUY
    )

    // Bát Quái Tiên Thiên: 1=Càn, 2=Đoài, 3=Ly, 4=Chấn, 5=Tốn, 6=Khảm, 7=Cấn, 8=Khôn
    // Chuỗi hào từ dưới lên (hào 1, 2, 3): 1 = Dương, 0 = Âm
    private val TRIGRAM_NAME = arrayOf("", "Càn (Trời)", "Đoài (Đầm)", "Ly (Hỏa)", "Chấn (Sấm)", "Tốn (Gió)", "Khảm (Nước)", "Cấn (Núi)", "Khôn (Đất)")
    private val TRIGRAM_LINES = arrayOf(
        intArrayOf(),
        intArrayOf(1, 1, 1), // 1 Càn
        intArrayOf(1, 1, 0), // 2 Đoài
        intArrayOf(1, 0, 1), // 3 Ly
        intArrayOf(1, 0, 0), // 4 Chấn
        intArrayOf(0, 1, 1), // 5 Tốn
        intArrayOf(0, 1, 0), // 6 Khảm
        intArrayOf(0, 0, 1), // 7 Cấn
        intArrayOf(0, 0, 0)  // 8 Khôn
    )
    private val TRIGRAM_ELEMENT = arrayOf(
        Element.KIM, Element.KIM, Element.KIM, Element.HOA, Element.MOC, Element.MOC, Element.THUY, Element.THO, Element.THO
    )

    // 12 Thần Hoàng Đạo / Hắc Đạo
    private val TWELVE_STARS = arrayOf(
        "Thanh Long" to true,
        "Minh Đường" to true,
        "Thiên Hình" to false,
        "Chu Tước" to false,
        "Kim Quỹ" to true,
        "Thiên Đức" to true,
        "Bạch Hổ" to false,
        "Ngọc Đường" to true,
        "Thiên Lao" to false,
        "Huyền Vũ" to false,
        "Tư Mệnh" to true,
        "Câu Trần" to false
    )
    // Khởi Thanh Long theo Tháng Âm (index 1..12)
    private val MONTH_THANH_LONG_START_CHI = intArrayOf(0, 0, 2, 4, 6, 8, 10, 0, 2, 4, 6, 8, 10)

    private val TWELVE_TRUC = arrayOf(
        "Kiến", "Trừ", "Mãn", "Bình", "Định", "Chấp",
        "Phá", "Nguy", "Thành", "Thu", "Khai", "Bế"
    )

    private val NAP_AM_30 = arrayOf(
        "Hải Trung Kim" to Element.KIM,
        "Lư Trung Hỏa" to Element.HOA,
        "Đại Lâm Mộc" to Element.MOC,
        "Lộ Bàng Thổ" to Element.THO,
        "Kiếm Phong Kim" to Element.KIM,
        "Sơn Đầu Hỏa" to Element.HOA,
        "Giản Hạ Thủy" to Element.THUY,
        "Thành Đầu Thổ" to Element.THO,
        "Bạch Lạp Kim" to Element.KIM,
        "Dương Liễu Mộc" to Element.MOC,
        "Tuyền Trung Thủy" to Element.THUY,
        "Ốc Thượng Thổ" to Element.THO,
        "Tích Lịch Hỏa" to Element.HOA,
        "Tùng Bách Mộc" to Element.MOC,
        "Trường Lưu Thủy" to Element.THUY,
        "Sa Trung Kim" to Element.KIM,
        "Sơn Hạ Hỏa" to Element.HOA,
        "Bình Địa Mộc" to Element.MOC,
        "Bích Thượng Thổ" to Element.THO,
        "Kim Bạch Kim" to Element.KIM,
        "Phú Đăng Hỏa" to Element.HOA,
        "Thiên Hà Thủy" to Element.THUY,
        "Đại Trạch Thổ" to Element.THO,
        "Thoa Xuyến Kim" to Element.KIM,
        "Tang Đố Mộc" to Element.MOC,
        "Đại Khê Thủy" to Element.THUY,
        "Sa Trung Thổ" to Element.THO,
        "Thiên Thượng Hỏa" to Element.HOA,
        "Thạch Lựu Mộc" to Element.MOC,
        "Đại Hải Thủy" to Element.THUY
    )

    private fun napAmPair(canIdx: Int, chiIdx: Int): Pair<String, Element> {
        // Tìm chỉ số trong 60 Hoa Giáp (0..59) bằng định lý thặng dư
        var idx60 = 0
        for (k in 0 until 60) {
            if (k % 10 == canIdx && k % 12 == chiIdx) {
                idx60 = k
                break
            }
        }
        return NAP_AM_30[(idx60 / 2) % 30]
    }

    fun napAmOf(canIdx: Int, chiIdx: Int): String = napAmPair(canIdx, chiIdx).first

    // 64 Quẻ Kinh Dịch theo (Thượng Quái 1..8, Hạ Quái 1..8)
    private val HEXAGRAMS = listOf(
        Hexagram(1, "Càn Vi Thiên", "Thuần Càn", 1, 1, "Thế lực mạnh mẽ, chính khí sung mãn, việc lớn dễ thành nếu giữ tâm ngay thẳng.", "Khởi nghiệp, nhậm chức, cầu công danh, ký kết lớn", "Nóng vội tự mãn, tranh cãi đối đầu trực diện"),
        Hexagram(2, "Khôn Vi Địa", "Thuần Khôn", 8, 8, "Thuận theo tự nhiên, lấy nhu thắng cương, kiên trì từng bước sẽ thu kết quả bền lâu.", "Gieo trồng, hợp tác phụ tá, cầu gia đạo bình an, tích lũy", "Đơn độc mạo hiểm, tự ý thay đổi kế hoạch lớn"),
        Hexagram(3, "Thủy Lôi Truân", "Truân", 6, 4, "Vạn sự khởi đầu nan, có thử thách ban đầu nhưng ẩn chứa sinh cơ phát triển.", "Kiên nhẫn đặt nền móng, tìm quý nhân hỗ trợ, học hỏi", "Vội vàng tiến công, bỏ dở giữa chừng"),
        Hexagram(4, "Sơn Thủy Mông", "Mông", 7, 6, "Mọi việc còn mờ mịt, cần hỏi bậc hiểu biết và chuẩn bị kỹ thông tin trước khi quyết.", "Học hành, hỏi cố vấn, rà soát hồ sơ", "Đầu tư theo cảm tính, tin lời đồn thổi"),
        Hexagram(5, "Thủy Thiên Nhu", "Nhu", 6, 1, "Thời cơ đang chín dần, biết chờ đúng lúc và giữ tinh thần vững sẽ có thu hoạch tốt.", "Chuẩn bị nguồn lực, chờ tin vui, ăn uống giao hảo", "Nóng ruột thúc ép tiến độ, liều lĩnh vượt rào"),
        Hexagram(6, "Thiên Thủy Tụng", "Tụng", 1, 6, "Dễ nảy sinh bất đồng quan điểm hoặc tranh chấp giấy tờ; hòa giải sớm là thượng sách.", "Hòa giải, thương lượng ôn hòa, rà soát hợp đồng", "Kiện tụng, tranh hơn thua lời qua tiếng lại"),
        Hexagram(7, "Địa Thủy Sư", "Sư", 8, 6, "Cần kỷ luật, kế hoạch rõ ràng và người dẫn dắt uy tín mới quy tụ được sức mạnh.", "Tổ chức đội nhóm, bàn chiến lược, quản lý tài chính", "Làm việc tùy hứng, phân tán lực lượng"),
        Hexagram(8, "Thủy Địa Tỷ", "Tỷ", 6, 8, "Khí chất hòa hợp, dễ tìm được người đồng lòng hỗ trợ; nên chủ động kết nối.", "Kết giao, hợp tác làm ăn, cầu duyên, gặp gỡ đối tác", "Chần chừ do dự để lỡ cơ duyên, tách rời tập thể"),
        Hexagram(9, "Phong Thiên Tiểu Súc", "Tiểu Súc", 5, 1, "Tài lộc tích tiểu thành đại, thích hợp việc vừa sức trước khi mở rộng quy mô.", "Tích góp vốn, chỉnh sửa chi tiết nhỏ, giao tiếp khéo", "Dốc hết vốn một lần, tranh chấp trong gia đạo"),
        Hexagram(10, "Thiên Trạch Lý", "Lý", 1, 2, "Cẩn trọng trong lời nói và hành xử chốn đông người; biết giữ lễ sẽ hóa nguy thành an.", "Đi đúng quy trình, kính trên nhường dưới, xử lý việc thận trọng", "Chủ quan khinh suất, nói lời thiếu cân nhắc"),
        Hexagram(11, "Địa Thiên Thái", "Thái", 8, 1, "Âm dương giao hòa, vận khí hanh thông, người trên kẻ dưới đồng thuận, cầu gì cũng thuận.", "Cầu tài, khai trương, xuất hành, ký kết, cưới hỏi", "Lơ là chủ quan quên phòng bị khi đang thuận lợi"),
        Hexagram(12, "Thiên Địa Bĩ", "Bĩ", 1, 8, "Bế tắc tạm thời, giao tiếp dễ lệch nhịp; nên thu mình tu dưỡng chờ thời chuyển biến.", "Kiểm điểm nội bộ, giữ tiền mặt, đọc sách tĩnh tâm", "Khai trương, đầu tư lớn, tranh luận gay gắt"),
        Hexagram(13, "Thiên Hỏa Đồng Nhân", "Đồng Nhân", 1, 3, "Hợp tác minh bạch cùng chí hướng sẽ tạo nên bước tiến vượt bậc.", "Hợp tác dự án, họp bàn công khai, kết nối bạn bè", "Giữ lợi ích riêng, chia rẽ nội bộ"),
        Hexagram(14, "Hỏa Thiên Đại Hữu", "Đại Hữu", 3, 1, "Ánh sáng rực rỡ trên cao, tài lộc và danh tiếng dồi dào, càng khiêm tốn càng bền vững.", "Mở rộng kinh doanh, ra mắt sản phẩm, cầu tài lộc", "Kiêu ngạo khoe khoang, chi tiêu phung phí"),
        Hexagram(15, "Địa Sơn Khiêm", "Khiêm", 8, 7, "Lấy đức khiêm nhường làm gốc thì việc khó cũng hóa hanh thông, được nhiều người nể trọng.", "Đàm phán, cầu học, làm việc thiện, giữ hòa khí", "Tự phụ coi thường người khác, phô trương"),
        Hexagram(16, "Lôi Địa Dự", "Dự", 4, 8, "Tinh thần phấn khởi, có sự chuẩn bị chu đáo từ trước nên việc tiến hành thuận buồm xuôi gió.", "Tổ chức sự kiện, khởi công, quảng bá, vui chơi gia đình", "Sa đà hưởng lạc mà quên việc chính"),
        Hexagram(17, "Trạch Lôi Tùy", "Tùy", 2, 4, "Linh hoạt thích ứng theo hoàn cảnh mới và lắng nghe ý kiến hay sẽ gặt hái thành công.", "Đi công tác, thay đổi phương pháp linh hoạt, giao lưu", "Cố chấp bảo thủ, đi ngược số đông vô ích"),
        Hexagram(18, "Sơn Phong Cổ", "Cổ", 7, 5, "Thời điểm dọn dẹp tồn đọng cũ, sửa sai và làm mới lại nề nếp gia đình hay công việc.", "Dọn dẹp nhà cửa, sửa sang, chấn chỉnh công việc tồn đọng", "Che giấu khuyết điểm, trì hoãn sửa đổi"),
        Hexagram(19, "Địa Trạch Lâm", "Lâm", 8, 2, "Cơ hội tốt đang tới gần, thái độ chân thành và bao dung sẽ thu phục được lòng người.", "Gặp gỡ khách hàng, nhận việc mới, thăm hỏi", "Vội mãn nguyện sớm, chủ quan thiếu kiểm tra"),
        Hexagram(20, "Phong Địa Quan", "Quan", 5, 8, "Nên quan sát tổng thể thật kỹ trước khi hành động; làm gương tốt tự nhiên có uy tín.", "Khảo sát thị trường, du lịch chiêm nghiệm, lập kế hoạch", "Hành động vội vàng khi chưa đủ dữ kiện"),
        Hexagram(21, "Hỏa Lôi Phệ Hạp", "Phệ Hạp", 3, 4, "Có nút thắt cần giải quyết dứt khoát và công minh để thông suốt đường đi.", "Giải quyết vướng mắc pháp lý/hợp đồng, đòi công bằng", "Nương tay với sai sót rõ ràng, kéo dài mâu thuẫn"),
        Hexagram(22, "Sơn Hỏa Bí", "Bí", 7, 3, "Vẻ ngoài trang nhã giúp thuận lợi trong giao tiếp, nhưng cốt lõi vẫn cần thực chất.", "Trang trí, nghệ thuật, hẹn hò, xây dựng hình ảnh", "Hình thức hào nhoáng nhưng thiếu nội dung thật"),
        Hexagram(23, "Sơn Địa Bác", "Bác", 7, 8, "Khí vận đang tiêu hao, cần giữ gốc rễ an toàn và tránh mở rộng phiêu lưu.", "Bảo toàn vốn, nghỉ ngơi tĩnh dưỡng, củng cố nền tảng", "Đầu tư mạo hiểm, vay mượn, động thổ lớn"),
        Hexagram(24, "Địa Lôi Phục", "Phục", 8, 4, "Dương khí quay trở lại, khởi đầu chu kỳ mới thuận lợi sau giai đoạn trầm lắng.", "Quay lại dự án cũ, hàn gắn quan hệ, bắt đầu thói quen tốt", "Hấp tấp ép thành quả ngay trong ngày đầu"),
        Hexagram(25, "Thiên Lôi Vô Vọng", "Vô Vọng", 1, 4, "Giữ tâm trong sáng thuận lẽ phải thì tự khắc an lành; tránh toan tính tham cầu quá mức.", "Làm việc chân chính, cầu bình an, y tế", "Mưu cầu phi nghĩa, kỳ vọng viển vông"),
        Hexagram(26, "Sơn Thiên Đại Súc", "Đại Súc", 7, 1, "Tích lũy tri thức và tài lực vững vàng; càng đi xa hay làm việc lớn càng có hậu thuẫn.", "Học cao, tích trữ tài sản, xuất hành xa, dự án dài hạn", "Tiêu xài thiếu tính toán, bỏ qua lời khuyên đúng"),
        Hexagram(27, "Sơn Lôi Di", "Di", 7, 4, "Chú trọng lời ăn tiếng nói và chế độ ăn uống dưỡng sinh; tự lập vững vàng thì phúc tới.", "Chăm sóc sức khỏe, ăn uống thanh đạm, nói lời thiện", "Nói lời thiếu giữ gìn, ăn uống thất thường, ỷ lại"),
        Hexagram(28, "Trạch Phong Đại Quá", "Đại Quá", 2, 5, "Trách nhiệm đang hơi nặng gánh, cần phân bổ lại nguồn lực và tìm điểm tựa vững.", "Chuyển hướng táo bạo có tính toán, giảm tải áp lực", "Gồng mình quá sức không lượng chừng hậu quả"),
        Hexagram(29, "Khảm Vi Thủy", "Thuần Khảm", 6, 6, "Gặp thử thách trùng điệp như vượt dòng nước xiết; giữ lòng tin và sự kiên định sẽ qua.", "Học hỏi chuyên sâu, rèn bản lĩnh, phòng thủy/giao thông", "Đi đường thủy mạo hiểm, vay nợ liều lĩnh"),
        Hexagram(30, "Ly Vi Hỏa", "Thuần Ly", 3, 3, "Trí tuệ sáng suốt rực rỡ, cần nương tựa người chính trực và giữ tâm ôn hòa lâu dài.", "Sáng tạo, thi cử, truyền thông, kiểm tra văn bản", "Nóng nảy bốc đồng, làm việc thiếu kiên nhẫn"),
        Hexagram(31, "Trạch Sơn Hàm", "Hàm", 2, 7, "Tâm đầu ý hợp, cảm ứng chân thành tự nhiên thu hút cơ hội và nhân duyên tốt đẹp.", "Cầu duyên, cưới hỏi, đàm phán thiện chí, hợp tác", "Toan tính vụ lợi làm mất sự chân thành"),
        Hexagram(32, "Lôi Phong Hằng", "Hằng", 4, 5, "Bền bỉ giữ vững đạo nghĩa và nhịp làm việc đều đặn sẽ mang lại thành quả vững chắc.", "Duy trì nghề nghiệp ổn định, hôn nhân, đầu tư dài hạn", "Thay đổi xoành xoạch, đứng núi này trông núi nọ"),
        Hexagram(33, "Thiên Sơn Độn", "Độn", 1, 7, "Biết lui một bước đúng lúc là trí tuệ để bảo toàn lực lượng và chờ thời cơ sáng hơn.", "Tạm lùi xem xét, du lịch nghỉ ngơi, chốt lời an toàn", "Cố đấm ăn xôi đối đầu khi thế bất lợi"),
        Hexagram(34, "Lôi Thiên Đại Tráng", "Đại Tráng", 4, 1, "Khí thế đang rất mạnh mẽ; kết hợp sức mạnh với nguyên tắc đúng đắn sẽ đại cát.", "Xúc tiến việc lớn, thi đấu, cải cách mạnh mẽ", "Lấy thế lấn người, nóng vội phá hỏng việc"),
        Hexagram(35, "Hỏa Địa Tấn", "Tấn", 3, 8, "Mặt trời mọc trên mặt đất, công danh và tài vận tiến triển nhanh chóng, gặp quý nhân.", "Thăng tiến, mở rộng làm ăn, trình bày ý tưởng", "Ngại khó không dám tiến bước khi cơ hội mở ra"),
        Hexagram(36, "Địa Hỏa Minh Di", "Minh Di", 8, 3, "Ánh sáng tạm ẩn dưới đất; hãy giấu tài khiêm tốn giữ mình, tránh va chạm thị phi.", "Giữ kín kế hoạch, làm việc âm thầm chắc chắn", "Khoe tài trước nơi ganh đua, tranh cãi với cấp trên"),
        Hexagram(37, "Phong Hỏa Gia Nhân", "Gia Nhân", 5, 3, "Gia đình yên ấm, nội bộ kỷ cương trên dưới thuận hòa thì ngoài xã hội ắt thành công.", "Sum họp gia đình, sửa sang bếp núc/nhà cửa, dạy dỗ con cái", "Bỏ bê việc nhà, nói lời tổn thương người thân"),
        Hexagram(38, "Hỏa Trạch Khuê", "Khuê", 3, 2, "Ý kiến dễ trái chiều trong việc lớn; hợp tác ở những việc nhỏ trước rồi dần dung hòa.", "Làm việc độc lập, tìm điểm chung nhỏ, lắng nghe", "Ép buộc người khác đồng thuận ngay trong việc lớn"),
        Hexagram(39, "Thủy Sơn Kiển", "Kiển", 6, 7, "Phía trước có trở ngại khó đi thẳng; dừng lại chỉnh đốn và tìm quý nhân hướng dẫn.", "Dừng kiểm tra kế hoạch, hỏi chuyên gia, tu dưỡng", "Cố chấp tiến lên khi chưa thông đường"),
        Hexagram(40, "Lôi Thủy Giải", "Giải", 4, 6, "Mây tan mưa tạnh, khó khăn bắt đầu được tháo gỡ; hành động nhanh gọn sẽ sớm nhẹ lòng.", "Giải quyết nợ đọng/hiểu lầm, tha thứ, khởi sự sớm", "Chần chừ để việc qua thời điểm vàng, bới móc chuyện cũ"),
        Hexagram(41, "Sơn Trạch Tổn", "Tổn", 7, 2, "Chịu thiệt nhỏ ban đầu hoặc tiết giảm chi phí thừa để đổi lấy lợi ích bền vững về sau.", "Tiết kiệm, cắt giảm khoản rườm rà, làm từ thiện", "Chi tiêu phô trương, bớt xén chỗ quan trọng"),
        Hexagram(42, "Phong Lôi Ích", "Ích", 5, 4, "Gió sấm trợ nhau, vận khí tăng trưởng mạnh mẽ; mạnh dạn giúp người cũng là tự ích mình.", "Ký kết, xuất hành, đầu tư sinh lời, học kỹ năng mới", "Ích kỷ giữ riêng, chần chừ bỏ qua vận may"),
        Hexagram(43, "Trạch Thiên Quải", "Quải", 2, 1, "Đã đến lúc quyết đoán dứt điểm việc tồn đọng, lấy sự ôn hòa và công khai làm phương châm.", "Công bố quyết định, dứt khoát loại bỏ thói xấu/rủi ro", "Dùng bạo lực ngôn từ, tự mãn thiếu đề phòng"),
        Hexagram(44, "Thiên Phong Cấu", "Cấu", 1, 5, "Có cuộc gặp gỡ bất ngờ mang nhiều biến số; tỉnh táo chọn lọc để không bị cuốn theo.", "Gặp gỡ xã giao, quan sát kỹ trước khi hứa", "Tin người vội vàng, ký kết bốc đồng ngay lần gặp đầu"),
        Hexagram(45, "Trạch Địa Tụy", "Tụy", 2, 8, "Khí tụ người hợp, thích hợp tụ họp lễ bái, hội họp đông người và tập hợp nguồn lực.", "Hội họp, khai trương, tế lễ tổ tiên, gom vốn", "Thiếu dự phòng rủi ro khi tụ tập đông người"),
        Hexagram(46, "Địa Phong Thăng", "Thăng", 8, 5, "Cây non vươn lên từ lòng đất, sự nghiệp từng bước đi lên bền vững, gặp bậc trên nâng đỡ.", "Phỏng vấn, xin việc, thăng chức, mở chi nhánh, xuất hành Nam", "Đốt cháy giai đoạn, muốn nhảy cóc bỏ qua nền tảng"),
        Hexagram(47, "Trạch Thủy Khốn", "Khốn", 2, 6, "Hoàn cảnh thử thách lòng kiên trì; giữ chữ tín và ít nói nhiều làm sẽ tự vượt thoát.", "Giữ chữ tín, tiết chế chi tiêu, rèn nội lực", "Than vãn bi quan, hứa hẹn suông khi chưa đủ lực"),
        Hexagram(48, "Thủy Phong Tỉnh", "Tỉnh", 6, 5, "Giếng nước nuôi sống muôn người; khơi thông lại nguồn lực sẵn có và nâng cao tay nghề sẽ có lộc.", "Nâng cấp chuyên môn, sửa chữa nguồn nước/hệ thống, giúp đỡ cộng đồng", "Thay đổi chỗ ở/chỗ làm vội vã mà bỏ phí nền sẵn có"),
        Hexagram(49, "Trạch Hỏa Cách", "Cách", 2, 3, "Thời điểm đổi mới mạnh mẽ những điều đã lỗi thời; chuẩn bị kỹ càng rồi hãy cải cách.", "Cải tiến công việc, thay đổi diện mạo, cập nhật công nghệ", "Thay đổi nửa vời khi chưa đủ điều kiện chín muồi"),
        Hexagram(50, "Hỏa Phong Đỉnh", "Đỉnh", 3, 5, "Vững chãi như chiếc đỉnh ba chân, cát tường cho việc lớn, thăng tiến và sum họp.", "Khai trương, ký kết lớn, cầu công danh, nhập trạch", "Thiếu tôn trọng quy chuẩn, đổi thay thất thường"),
        Hexagram(51, "Chấn Vi Lôi", "Thuần Chấn", 4, 4, "Tiếng sấm chấn động bất ngờ nhưng giữ được sự bình tĩnh sẽ biến giật mình thành cơ hội.", "Thức tỉnh đổi mới, kiểm tra an toàn điện/nhà cửa", "Hoảng loạn mất bình tĩnh khi có tin đột xuất"),
        Hexagram(52, "Cấn Vi Sơn", "Thuần Cấn", 7, 7, "Vững vàng như núi cao; biết dừng đúng lúc và giữ tâm tĩnh tại sẽ tránh được sai lầm.", "Thiền định, tổng kết, bảo toàn thành quả, chờ đợi", "Ham di chuyển liên tục, hấp tấp thay đổi"),
        Hexagram(53, "Phong Sơn Tiệm", "Tiệm", 5, 7, "Tiến triển tuần tự theo đúng nghi lễ và thứ tự, chậm mà chắc, hậu vận tốt đẹp.", "Cưới hỏi, mua nhà, học tập dài hạn, thăng tiến từng bước", "Vội vàng đốt cháy trình tự, thiếu kiên nhẫn"),
        Hexagram(54, "Lôi Trạch Quy Muội", "Quy Muội", 4, 2, "Cẩn thận trong quan hệ tình cảm và thỏa thuận hợp tác; nhìn kỹ bản chất trước khi gắn bó.", "Rà soát kỹ điều khoản, giữ chừng mực đúng vai trò", "Kết hôn vội, ký hợp đồng chỉ nhìn lợi trước mắt"),
        Hexagram(55, "Lôi Hỏa Phong", "Phong", 4, 3, "Thịnh vượng rực rỡ như mặt trời chính ngọ; phát huy ngay khi đang sáng và chuẩn bị bước kế.", "Trình diễn, kinh doanh sôi động, hoàn thành mục tiêu", "Lo âu thái quá hoặc ngủ quên trên đỉnh cao"),
        Hexagram(56, "Hỏa Sơn Lữ", "Lữ", 3, 7, "Đang trên đường dịch chuyển xa nhà; khiêm tốn lễ độ và bảo quản hành lý giấy tờ thật kỹ.", "Du lịch, công tác xa, giao lưu văn hóa", "Gây gổ nơi đất khách, đầu tư cố định thiếu an toàn"),
        Hexagram(57, "Tốn Vi Phong", "Thuần Tốn", 5, 5, "Như làn gió nhẹ thấm sâu bền bỉ; mềm mỏng thuyết phục từng bước sẽ đạt thành tựu.", "Thuyết phục khéo léo, ký hợp đồng nhỏ, buôn bán linh hoạt", "Do dự thiếu quyết đoán quá lâu"),
        Hexagram(58, "Đoài Vi Trạch", "Thuần Đoài", 2, 2, "Niềm vui lan tỏa qua lời nói ôn hòa; chia sẻ lợi ích chung sẽ càng thêm bạn thêm lộc.", "Giao lưu, đàm phán vui vẻ, ca hát, học ngôn ngữ", "Khẩu thiệt thị phi, nói đùa quá trớn mất lòng"),
        Hexagram(59, "Phong Thủy Hoán", "Hoán", 5, 6, "Gió thổi tan băng giá; giải tỏa khúc mắc, rộng lượng quy tụ lòng người rất cát lợi.", "Xuất hành xa, hòa giải bất đồng, làm mới không khí", "Ích kỷ co cụm giữ cái tôi cá nhân"),
        Hexagram(60, "Thủy Trạch Tiết", "Tiết", 6, 2, "Biết đặt giới hạn hợp lý và tiết chế vừa phải sẽ giữ được niềm vui lâu bền.", "Lập ngân sách chi tiêu, đặt kỷ luật sinh hoạt", "Khắt khe cực đoan quá mức hoặc buông thả chi tiêu"),
        Hexagram(61, "Phong Trạch Trung Phu", "Trung Phu", 5, 2, "Lòng thành tín cảm hóa được cả người khó tính nhất; việc khó cũng dần hanh thông.", "Ký kết dựa trên uy tín, cầu duyên, hòa giải, thi cử", "Nói dối, hứa suông, đa nghi thiếu tin cậy"),
        Hexagram(62, "Lôi Sơn Tiểu Quá", "Tiểu Quá", 4, 7, "Làm việc nhỏ thì thành, việc quá lớn nên thu gọn; khiêm nhường cẩn trọng sẽ bình an.", "Sắp xếp công việc chi tiết, thăm viếng, việc nội bộ", "Khởi đại sự mạo hiểm, phô trương thanh thế"),
        Hexagram(63, "Thủy Hỏa Ký Tế", "Ký Tế", 6, 3, "Việc đã cơ bản viên mãn vào guồng; tiếp tục chăm chút cẩn thận để giữ thành quả bền lâu.", "Hoàn tất nghiệm thu, giữ nhịp ổn định, tri ân đối tác", "Chủ quan buông lỏng ngay sau khi vừa đạt kết quả"),
        Hexagram(64, "Hỏa Thủy Vị Tế", "Vị Tế", 3, 6, "Chưa hoàn tất hẳn nhưng giàu tiềm năng chuyển mình; cân nhắc kỹ từng bước cuối sẽ thành.", "Rà soát khâu cuối, chuẩn bị cho chặng mới, học hỏi thêm", "Nóng vội kết thúc ẩu khi chưa kiểm tra kỹ")
    )

    private fun hexagramByTrigrams(upper: Int, lower: Int): Hexagram =
        HEXAGRAMS.firstOrNull { it.upperTrigram == upper && it.lowerTrigram == lower } ?: HEXAGRAMS[0]

    private fun trigramFromLines(l0: Int, l1: Int, l2: Int): Int {
        for (i in 1..8) {
            val t = TRIGRAM_LINES[i]
            if (t[0] == l0 && t[1] == l1 && t[2] == l2) return i
        }
        return 1
    }

    private fun generates(a: Element, b: Element): Boolean = when (a) {
        Element.MOC -> b == Element.HOA
        Element.HOA -> b == Element.THO
        Element.THO -> b == Element.KIM
        Element.KIM -> b == Element.THUY
        Element.THUY -> b == Element.MOC
    }

    private fun conquers(a: Element, b: Element): Boolean = when (a) {
        Element.MOC -> b == Element.THO
        Element.THO -> b == Element.THUY
        Element.THUY -> b == Element.HOA
        Element.HOA -> b == Element.KIM
        Element.KIM -> b == Element.MOC
    }

    fun elementWhichGenerates(target: Element): Element = when (target) {
        Element.MOC -> Element.THUY
        Element.HOA -> Element.MOC
        Element.THO -> Element.HOA
        Element.KIM -> Element.THO
        Element.THUY -> Element.KIM
    }

    fun computeBaTu(profile: BirthProfile): BaTuSummary {
        val sd: Int
        val sm: Int
        val sy: Int
        val ld: Int
        val lm: Int
        val ly: Int
        if (profile.isLunar) {
            ld = profile.day.coerceIn(1, 30)
            lm = profile.month.coerceIn(1, 12)
            ly = profile.year.coerceIn(1920, 2060)
            val s = LunarCalendar.convertLunar2Solar(ld, lm, ly, 0, 7.0)
            if (s[0] > 0) {
                sd = s[0]; sm = s[1]; sy = s[2]
            } else {
                sd = ld.coerceAtMost(28); sm = lm; sy = ly
            }
        } else {
            sd = profile.day.coerceIn(1, 31)
            sm = profile.month.coerceIn(1, 12)
            sy = profile.year.coerceIn(1920, 2060)
            val l = LunarCalendar.convertSolar2Lunar(sd, sm, sy, 7.0)
            ld = l[0]; lm = l[1]; ly = l[2]
        }

        val yCan = ((ly + 6) % 10 + 10) % 10
        val yChi = ((ly + 8) % 12 + 12) % 12
        // Ngũ Hổ Độn tính Can Tháng: Giáp/Kỷ khởi Bính(2) Dần; Ất/Canh khởi Mậu(4)...
        val mCan = (((yCan % 5) * 2 + 2) + (lm - 1)) % 10
        val mChi = (lm + 1) % 12

        val jd = LunarCalendar.jdFromDate(sd, sm, sy)
        val dCan = ((jd + 9) % 10 + 10) % 10
        val dChi = ((jd + 1) % 12 + 12) % 12

        // Ngũ Thử Độn tính Can Giờ: Giáp/Kỷ khởi Giáp(0) Tý...
        val hChi = profile.hourIndex.coerceIn(0, 11)
        val hCan = ((dCan % 5) * 2 + hChi) % 10

        val yearP = Pillar(yCan, yChi)
        val monthP = Pillar(mCan, mChi)
        val dayP = Pillar(dCan, dChi)
        val hourP = Pillar(hCan, hChi)

        val counts = mutableMapOf<Element, Int>().apply {
            Element.values().forEach { this[it] = 0 }
        }
        listOf(yearP, monthP, dayP, hourP).forEach { p ->
            counts[p.canElement] = (counts[p.canElement] ?: 0) + 1
            counts[p.chiElement] = (counts[p.chiElement] ?: 0) + 1
        }

        val maxCount = counts.values.maxOrNull() ?: 0
        val minCount = counts.values.minOrNull() ?: 0
        val strong = counts.filterValues { it == maxCount }.keys.toList()
        val weak = counts.filterValues { it == minCount }.keys.toList()

        // Nhật chủ (Can ngày) + Dụng thần bổ khuyết ngũ hành yếu hoặc trợ Nhật chủ
        val dayMaster = dayP.canElement
        val support = elementWhichGenerates(dayMaster)
        val useful = when {
            (counts[dayMaster] ?: 0) + (counts[support] ?: 0) <= 2 -> support
            weak.isNotEmpty() -> weak.first()
            else -> support
        }

        val (_, menhEl) = napAmPair(yCan, yChi)
        return BaTuSummary(
            solarDateLabel = String.format("%02d/%02d/%04d DL", sd, sm, sy),
            lunarDateLabel = String.format("%02d/%02d/%04d ÂL (%s)", ld, lm, ly, yearP.text),
            yearPillar = yearP,
            monthPillar = monthP,
            dayPillar = dayP,
            hourPillar = hourP,
            elementCounts = counts,
            strongElements = strong,
            weakElements = weak,
            usefulElement = useful,
            menhNapAm = yearP.napAm,
            menhElement = menhEl
        )
    }

    fun analyzeDay(dd: Int, mm: Int, yy: Int): DayDetails {
        val lunar = LunarCalendar.convertSolar2Lunar(dd, mm, yy, 7.0)
        val lMonth = lunar[1].coerceIn(1, 12)
        val lYear = lunar[2]

        val yCan = ((lYear + 6) % 10 + 10) % 10
        val yChi = ((lYear + 8) % 12 + 12) % 12
        val mCan = (((yCan % 5) * 2 + 2) + (lMonth - 1)) % 10
        val mChi = (lMonth + 1) % 12

        val jd = LunarCalendar.jdFromDate(dd, mm, yy)
        val dCan = ((jd + 9) % 10 + 10) % 10
        val dChi = ((jd + 1) % 12 + 12) % 12

        val startChi = MONTH_THANH_LONG_START_CHI[lMonth]
        val starIdx = ((dChi - startChi) % 12 + 12) % 12
        val (starName, isHoangDao) = TWELVE_STARS[starIdx]

        val trucIdx = ((dChi - mChi) % 12 + 12) % 12
        val trucName = TWELVE_TRUC[trucIdx]
        val trucGood = trucName in setOf("Trừ", "Mãn", "Định", "Thành", "Thu", "Khai")

        // Giờ Hoàng Đạo trong ngày theo Chi ngày (với offsets chuẩn)
        val hdStart = when (dChi % 6) {
            0 -> 0 // Tý / Ngọ: Tý, Sửu, Mão, Ngọ, Thân, Dậu
            1 -> 2 // Sửu / Mùi: Dần, Mão, Tỵ, Thân, Tuất, Hợi
            2 -> 4 // Dần / Thân
            3 -> 6 // Mão / Dậu
            4 -> 8 // Thìn / Tuất
            else -> 10 // Tỵ / Hợi
        }
        val hdOffsets = intArrayOf(0, 1, 3, 6, 8, 9)
        val hdHours = hdOffsets.map { off ->
            val hIdx = (hdStart + off) % 12
            val startH = ((hIdx * 2 - 1) + 24) % 24
            val endH = (startH + 2) % 24
            "${CHI[hIdx]} (${startH}-${endH}h)"
        }

        val xungChi1 = (dChi + 6) % 12
        val xungCan1 = (dCan + 4) % 10
        val xungCan2 = (dCan + 6) % 10
        val conflict = "${CAN[xungCan1]} ${CHI[xungChi1]}, ${CAN[xungCan2]} ${CHI[xungChi1]}"

        val (napAmStr, dayEl) = napAmPair(dCan, dChi)

        val (good, avoid) = when (trucName) {
            "Kiến" -> listOf("Xuất hành, nhậm chức, bàn kế hoạch", "Gặp gỡ cấp trên, đề xuất việc mới") to listOf("Động thổ lớn, đào giếng", "Kiện tụng tranh cãi")
            "Trừ" -> listOf("Dọn dẹp nhà cửa, chữa bệnh, cắt tóc", "Giải trừ vướng mắc, hoàn tất tồn đọng") to listOf("Vay tiền mới, ký hợp đồng rủi ro cao")
            "Mãn" -> listOf("Khai trương, cầu tài, giao dịch, nhập kho", "Tiệc mừng, gặp gỡ khách hàng") to listOf("Châm ngòi tranh chấp, kiện tụng")
            "Bình" -> listOf("Sửa sang nhẹ, giao lưu ôn hòa, giữ nhịp công việc", "Cúng bái bình an") to listOf("Đầu tư mạo hiểm tất tay")
            "Định" -> listOf("Ký hợp đồng, cưới hỏi, nhập trạch, lập kế hoạch", "Giao ước lâu dài") to listOf("Kiện tụng, đi xa thay đổi đột ngột")
            "Chấp" -> listOf("Xây dựng, ký nhận, thu hồi công nợ, tuyển dụng", "Gieo trồng chăm bón") to listOf("Xuất kho tiền lớn, dọn nhà vội")
            "Phá" -> listOf("Tháo dỡ đồ cũ, chữa bệnh, dọn bỏ thói quen xấu") to listOf("Khai trương, cưới hỏi, ký kết hợp đồng lớn", "Mua sắm tài sản giá trị")
            "Nguy" -> listOf("Cầu an, kiểm tra an toàn, nghỉ ngơi tĩnh dưỡng") to listOf("Leo cao, đi đường thủy, khởi công mạo hiểm")
            "Thành" -> listOf("Khai trương, ký kết, nhập học, cưới hỏi, nhậm chức", "Hoàn thiện dự án quan trọng") to listOf("Kiện tụng, tranh chấp chia rẽ")
            "Thu" -> listOf("Thu hoạch, nhận tiền, mua sắm đồ dùng, nạp tài", "Gặp gỡ bạn cũ") to listOf("Khởi công đào móng mới, đi xa dài ngày")
            "Khai" -> listOf("Khai trương, mở cửa hàng, xuất hành, học hành", "Cầu tài, kết giao đối tác mới") to listOf("Chuyện buồn, tranh cãi nóng giận")
            else -> listOf("Đóng sổ sách, tích trữ, nghỉ ngơi bảo toàn sức", "Dọn gọn bàn làm việc") to listOf("Khai trương, nhậm chức, xuất hành xa")
        }

        return DayDetails(
            canChiDay = "${CAN[dCan]} ${CHI[dChi]}",
            canChiMonth = "${CAN[mCan]} ${CHI[mChi]}",
            canChiYear = "${CAN[yCan]} ${CHI[yChi]}",
            napAm = napAmStr,
            dayElement = dayEl,
            starName = starName,
            isHoangDao = isHoangDao,
            trucName = trucName,
            trucGood = trucGood,
            hoangDaoHours = hdHours,
            conflictAges = conflict,
            dayGoodFor = good,
            dayAvoidFor = avoid
        )
    }

    fun consult(
        targetDay: Int,
        targetMonth: Int,
        targetYear: Int,
        currentHour: Int,
        profile: BirthProfile,
        questionRaw: String
    ): ConsultationResult {
        val dayDetails = analyzeDay(targetDay, targetMonth, targetYear)
        val baTu = computeBaTu(profile)

        val lunar = LunarCalendar.convertSolar2Lunar(targetDay, targetMonth, targetYear, 7.0)
        val lDay = lunar[0]
        val lMonth = lunar[1]
        val lYear = lunar[2]
        val yChiNum = (((lYear + 8) % 12) + 12) % 12 + 1
        val hourChiIdx = ((currentHour + 1) / 2) % 12
        val hourNum = hourChiIdx + 1

        val qClean = questionRaw.trim().ifEmpty { "Hỏi vận trình công việc & sự thuận lợi trong ngày" }
        val qHash = abs(qClean.lowercase().fold(0) { acc, ch -> (acc * 31 + ch.code) and 0x7FFFFFFF })

        // Mai Hoa Dịch Số kết hợp Bát Tự bản thân + Ngày/Giờ + Tần số câu hỏi
        val upperSeed = yChiNum + lMonth + lDay + (baTu.yearPillar.canIdx + 1) + (qHash % 13)
        val lowerSeed = upperSeed + hourNum + (baTu.dayPillar.canIdx + 1) + ((qHash / 13) % 11)
        val upperTri = ((upperSeed - 1) % 8) + 1
        val lowerTri = ((lowerSeed - 1) % 8) + 1
        val movingLine = ((lowerSeed - 1) % 6) + 1

        val mainHex = hexagramByTrigrams(upperTri, lowerTri)

        // Lập quẻ biến bằng cách đảo Hào động (1..6)
        val lo = TRIGRAM_LINES[lowerTri].copyOf()
        val up = TRIGRAM_LINES[upperTri].copyOf()
        if (movingLine <= 3) {
            lo[movingLine - 1] = 1 - lo[movingLine - 1]
        } else {
            up[movingLine - 4] = 1 - up[movingLine - 4]
        }
        val changedLower = trigramFromLines(lo[0], lo[1], lo[2])
        val changedUpper = trigramFromLines(up[0], up[1], up[2])
        val changedHex = hexagramByTrigrams(changedUpper, changedLower)

        // Thể / Dụng: quái không chứa hào động là Thể, chứa hào động là Dụng
        val theIsUpper = movingLine <= 3
        val theTri = if (theIsUpper) upperTri else lowerTri
        val dungTri = if (theIsUpper) lowerTri else upperTri
        val theEl = TRIGRAM_ELEMENT[theTri]
        val dungEl = TRIGRAM_ELEMENT[dungTri]

        val (theDungText, theDungScore) = when {
            theEl == dungEl -> "Tỷ Hòa (${theEl.viName} gặp ${dungEl.viName}) · Tự tin chủ động, dễ đồng thuận" to 18
            generates(dungEl, theEl) -> "Dụng Sinh Thể (${dungEl.viName} sinh ${theEl.viName}) · Đại cát, có quý nhân phù trợ" to 24
            conquers(theEl, dungEl) -> "Thể Khắc Dụng (${theEl.viName} chế ${dungEl.viName}) · Việc thành nếu kiên trì nắm thế chủ động" to 14
            generates(theEl, dungEl) -> "Thể Sinh Dụng (${theEl.viName} sinh ${dungEl.viName}) · Có hao tâm tốn sức mới thu kết quả" to 4
            else -> "Dụng Khắc Thể (${dungEl.viName} khắc ${theEl.viName}) · Cần thận trọng, chưa nên hấp tấp" to -12
        }

        // Tương tác giữa Bát Tự bản thân và Ngày đang xem
        val targetJd = LunarCalendar.jdFromDate(targetDay, targetMonth, targetYear)
        val dayChiIdx = ((targetJd + 1) % 12 + 12) % 12
        val birthYearChi = baTu.yearPillar.chiIdx
        val birthDayChi = baTu.dayPillar.chiIdx
        val usefulEl = baTu.usefulElement

        var baTuScore = 50
        val compatNotes = mutableListOf<String>()
        when {
            dayDetails.dayElement == usefulEl -> {
                baTuScore += 18
                compatNotes += "Ngũ hành ngày (${dayDetails.dayElement.viName}) trùng Dụng Thần của bạn → vượng khí rất tốt"
            }
            generates(dayDetails.dayElement, usefulEl) -> {
                baTuScore += 14
                compatNotes += "Ngày (${dayDetails.dayElement.viName}) tương sinh cho Dụng Thần (${usefulEl.viName}) → dễ gặp trợ lực"
            }
            conquers(dayDetails.dayElement, baTu.dayPillar.canElement) -> {
                baTuScore -= 10
                compatNotes += "Ngày (${dayDetails.dayElement.viName}) hơi khắc Nhật Chủ (${baTu.dayPillar.canElement.viName}) → giữ điềm tĩnh, tránh áp lực"
            }
            else -> {
                baTuScore += 6
                compatNotes += "Ngũ hành ngày (${dayDetails.dayElement.viName}) và Bát Tự giữ thế bình hòa"
            }
        }

        if ((birthYearChi + 6) % 12 == dayChiIdx) {
            baTuScore -= 14
            compatNotes += "Địa Chi ngày (${CHI[dayChiIdx]}) xung Chi năm sinh (${CHI[birthYearChi]}) → cẩn trọng đi lại & lời nói"
        } else if ((birthYearChi + 4) % 12 == dayChiIdx || (birthYearChi + 8) % 12 == dayChiIdx) {
            baTuScore += 12
            compatNotes += "Địa Chi ngày (${CHI[dayChiIdx]}) Tam Hợp với tuổi (${CHI[birthYearChi]}) → thuận lợi nhân duyên & hợp tác"
        }
        if ((birthDayChi + dayChiIdx) % 12 == 1) {
            baTuScore += 8
            compatNotes += "Nhật chi Lục Hợp âm thầm trợ vận"
        }
        if (dayDetails.isHoangDao) baTuScore += 8 else baTuScore -= 4
        if (dayDetails.trucGood) baTuScore += 6 else baTuScore -= 4

        val totalScore = (baTuScore + theDungScore).coerceIn(28, 97)
        val verdict = when {
            totalScore >= 80 -> "Đại Cát · Rất Thuận Lợi ($totalScore%)"
            totalScore >= 65 -> "Cát Lợi · Nên Triển Khai ($totalScore%)"
            totalScore >= 50 -> "Bình Hòa · Làm Chậm Mà Chắc ($totalScore%)"
            else -> "Thận Trọng · Chờ Thời Hoặc Chuẩn Bị Kỹ ($totalScore%)"
        }

        val topicTailored = buildTopicGuidance(qClean, mainHex, changedHex, dayDetails, totalScore)
        val goodList = mutableListOf<String>().apply {
            add(topicTailored.first)
            add("Theo Quẻ ${mainHex.pureName}: ${mainHex.adviceGood}")
            addAll(dayDetails.dayGoodFor)
            add("Chọn giờ Hoàng Đạo: ${dayDetails.hoangDaoHours.take(3).joinToString(", ")}")
        }
        val avoidList = mutableListOf<String>().apply {
            add(topicTailored.second)
            add("Theo Quẻ ${mainHex.pureName}: ${mainHex.adviceAvoid}")
            addAll(dayDetails.dayAvoidFor)
            add("Tránh xung tuổi ngày: ${dayDetails.conflictAges}")
        }

        val mainReading = buildString {
            append("Với việc \"$qClean\": Quẻ Chủ ${mainHex.hanName} (động Hào $movingLine) biến sang ${changedHex.hanName}. ")
            append(mainHex.summary)
            append(" Xu hướng về sau (${changedHex.pureName}): ${changedHex.summary}")
        }

        val luckyTips = "Màu hợp Dụng Thần (${usefulEl.viName}): ${usefulEl.colorHint} · " +
            "Giờ đẹp: ${dayDetails.hoangDaoHours.take(4).joinToString(", ")}"

        return ConsultationResult(
            dayDetails = dayDetails,
            baTu = baTu,
            mainHexagram = mainHex,
            changedHexagram = changedHex,
            movingLine = movingLine,
            theTrigramName = TRIGRAM_NAME[theTri],
            dungTrigramName = TRIGRAM_NAME[dungTri],
            theDungRelation = theDungText,
            baTuCompatibility = compatNotes.joinToString("\n• ", prefix = "• "),
            scorePct = totalScore,
            verdictTitle = verdict,
            mainReading = mainReading,
            goodActions = goodList.distinct(),
            avoidActions = avoidList.distinct(),
            luckyTips = luckyTips
        )
    }

    private fun buildTopicGuidance(
        question: String,
        mainHex: Hexagram,
        changedHex: Hexagram,
        day: DayDetails,
        score: Int
    ): Pair<String, String> {
        val q = question.lowercase()
        val isPositive = score >= 62
        return when {
            q.contains("tiền") || q.contains("tài") || q.contains("kinh doanh") || q.contains("bán") || q.contains("đầu tư") || q.contains("khai trương") -> {
                if (isPositive) {
                    "Chốt đơn, mở bán, thu hồi công nợ và tiếp đón khách hàng mới trong giờ Hoàng Đạo" to
                        "Không cho vay nóng cảm tính hoặc rót hết vốn khi chưa có phương án dự phòng"
                } else {
                    "Kiểm tra sổ sách, tối ưu dòng tiền hiện có và chăm sóc khách quen" to
                        "Kiêng mở rộng tất tay, ký hợp đồng rủi ro cao hay mua tài sản vượt ngân sách"
                }
            }
            q.contains("ký") || q.contains("hợp đồng") || q.contains("việc") || q.contains("làm") || q.contains("xin việc") || q.contains("thăng") -> {
                if (isPositive) {
                    "Trình bày kế hoạch rõ ràng, ký kết điều khoản minh bạch và giữ chữ tín" to
                        "Không bỏ qua điều khoản nhỏ hoặc hẹn giờ gấp gáp cuối ngày"
                } else {
                    "Soạn thảo dự thảo, rà soát lại số liệu và lắng nghe thêm ý kiến đồng nghiệp" to
                        "Kiêng tranh cãi thẳng mặt với cấp trên/đối tác hoặc quyết định nóng vội"
                }
            }
            q.contains("xuất hành") || q.contains("đi") || q.contains("du lịch") || q.contains("xe") -> {
                if (isPositive) {
                    "Xuất hành theo giờ Hoàng Đạo đầu ngày, giữ tâm thế hoan hỉ và chuẩn bị hành lý sớm" to
                        "Tránh đi vào giờ khuya mệt mỏi và kiểm tra kỹ lộ trình thời tiết"
                } else {
                    "Kiểm tra xe cộ, giấy tờ tùy thân và đi đúng tốc độ an toàn" to
                        "Kiêng di chuyển vội vã trong giờ xấu hoặc tranh đường nơi đông đúc"
                }
            }
            q.contains("cưới") || q.contains("yêu") || q.contains("duyên") || q.contains("gia đình") -> {
                if (isPositive) {
                    "Gặp gỡ chân thành, bàn chuyện tương lai nhẹ nhàng và sum họp gia đình" to
                        "Không nhắc chuyện cũ gây hiểu lầm, tránh nói lời nặng khi mệt"
                } else {
                    "Lắng nghe kiên nhẫn, nhường nhịn nhau một bước để giữ hòa khí" to
                        "Kiêng quyết định chia tay hay cãi vã trong lúc nóng giận"
                }
            }
            q.contains("nhà") || q.contains("đất") || q.contains("xây") || q.contains("nhập trạch") || q.contains("sửa") -> {
                if (isPositive) {
                    "Khởi công phần việc nhẹ, dọn dẹp gọn gàng, xem hướng và chọn giờ Hoàng Đạo" to
                        "Tránh thay đổi thiết kế đột ngột làm chậm tiến độ chung"
                } else {
                    "Khảo sát mặt bằng, lập bản vẽ và chuẩn bị vật tư trước khi động chạm lớn" to
                        "Kiêng động thổ đại sự vào giờ xung khắc tuổi"
                }
            }
            else -> {
                val good = "Thuận theo khí Quẻ ${changedHex.pureName}: chủ động chuẩn bị kỹ và làm từng bước chắc chắn"
                val bad = "Tránh hấp tấp theo cảm xúc nhất thời hoặc bỏ qua dấu hiệu cảnh báo nhỏ (${day.trucName})"
                good to bad
            }
        }
    }
}
