package com.ferry.util;

/**
 * 船票二维码载荷解析。
 *
 * 新票码为 {@code FT1-} 加 16 位随机字符，只含票务令牌，不含姓名、身份证和手机号。
 * 同时兼容历史上已经打印或保存的两种票码：
 * {@code QR-订单号-序号} 和 {@code FERRY-订单号-船票ID}。
 */
public final class QrPayload {

    public static final String LEGACY_SEQUENCE_PREFIX = "QR-";
    public static final String LEGACY_TICKET_PREFIX = "FERRY-";
    private static final int MAX_LENGTH = 200;

    public enum Kind { TOKEN, LEGACY_SEQUENCE, LEGACY_TICKET_ID }

    private final Kind kind;
    private final String raw;
    private final String token;
    private final String orderNo;
    private final int ticketId;
    private final int ticketSequence;

    private QrPayload(Kind kind, String raw, String token, String orderNo,
                      int ticketId, int ticketSequence) {
        this.kind = kind;
        this.raw = raw;
        this.token = token;
        this.orderNo = orderNo;
        this.ticketId = ticketId;
        this.ticketSequence = ticketSequence;
    }

    /** 解析扫码枪或手输内容，格式不合法时返回 null。 */
    public static QrPayload parse(String text) {
        if (text == null) return null;
        String raw = text.trim();
        if (raw.isEmpty() || raw.length() > MAX_LENGTH) return null;
        String upper = raw.toUpperCase();

        if (upper.startsWith(QrCodeUtil.TOKEN_PREFIX)) {
            if (!isToken(upper)) return null;
            return new QrPayload(Kind.TOKEN, upper, upper, null, 0, 0);
        }
        if (upper.startsWith(LEGACY_SEQUENCE_PREFIX)) {
            int cut = upper.lastIndexOf('-');
            if (cut <= LEGACY_SEQUENCE_PREFIX.length() || cut == upper.length() - 1) return null;
            String orderNo = upper.substring(LEGACY_SEQUENCE_PREFIX.length(), cut);
            int seq = positiveInt(upper.substring(cut + 1));
            if (!isOrderNo(orderNo) || seq <= 0) return null;
            return new QrPayload(Kind.LEGACY_SEQUENCE, upper, null, orderNo, 0, seq);
        }
        if (upper.startsWith(LEGACY_TICKET_PREFIX)) {
            int cut = upper.lastIndexOf('-');
            if (cut <= LEGACY_TICKET_PREFIX.length() || cut == upper.length() - 1) return null;
            String orderNo = upper.substring(LEGACY_TICKET_PREFIX.length(), cut);
            int ticketId = positiveInt(upper.substring(cut + 1));
            if (!isOrderNo(orderNo) || ticketId <= 0) return null;
            return new QrPayload(Kind.LEGACY_TICKET_ID, upper, null, orderNo, ticketId, 0);
        }
        return null;
    }

    /**
     * 页面展示和编码使用的票码。历史数据缺少 qr_code 时生成仍可被检票端识别的兜底值，
     * 保证“页面上看得到的二维码，检票台一定扫得动”。
     */
    public static String display(String stored, String orderNo, int ticketId) {
        String value = stored == null ? "" : stored.trim();
        if (!value.isEmpty() && parse(value) != null) return value;
        if (orderNo == null || orderNo.trim().isEmpty()) return "";
        return LEGACY_TICKET_PREFIX + orderNo.trim().toUpperCase() + "-" + ticketId;
    }

    private static boolean isToken(String value) {
        if (value.length() > 50) return false;
        String body = value.substring(QrCodeUtil.TOKEN_PREFIX.length());
        if (body.length() < 8 || body.length() > 40) return false;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            boolean ok = (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z');
            if (!ok) return false;
        }
        return true;
    }

    private static boolean isOrderNo(String value) {
        if (value.length() < 6 || value.length() > 32) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean ok = (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z');
            if (!ok) return false;
        }
        return true;
    }

    private static int positiveInt(String value) {
        try {
            int n = Integer.parseInt(value);
            return n > 0 ? n : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public Kind getKind() { return kind; }
    public String getRaw() { return raw; }
    public String getToken() { return token; }
    public String getOrderNo() { return orderNo; }
    public int getTicketId() { return ticketId; }
    public int getTicketSequence() { return ticketSequence; }
}
