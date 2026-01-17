/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Shared.constant;

/**
 *
 * @author Phat Dat < dat at 05.phatdat@gmail.com >
 */
public class StreamData {

    private StreamData() {
        // prevent new
    }

    /* Cách đọc hiểu đống bên dưới?
        => Đống bên dưới được viết comment theo cấu trúc sau:

        Tên type // mô tả / dữ liệu gửi đi từ client / dữ liệu trả về từ server
     */
    public enum Type {
        // ================== security ==================
        AESKEY, // client gửi aes key cho server / aeskey đã được mã hóa / server không cần phản hồi

        // ================== auth ======================
        LOGIN, // chức năng đăng nhập / email, password / success hoặc failed
        SIGNUP, // chức năng đăng ký / thông tin đăng ký / success hoặc failed
        LOGOUT, // chức năng đăng xuất / không cần dữ liệu thêm / success hoặc failed

        // ================== main menu =================
        LIST_ROOM, // lấy danh sách phòng hiện tại / ko cần dữ liệu thêm / dữ liệu danh sách phòng
        LIST_ONLINE, // lấy danh sách người chơi đang online / không cần dữ liệu thêm / dữ liệu danh sách online
        CREATE_ROOM, // chức năng tạo phòng / không cần dữ liệu thêm / success hoặc failed
        JOIN_ROOM, // chức năng vào phòng / id phòng / success hoặc failed
        WATCH_ROOM, // chức năng vào xem / id phòng / success hoặc failed

        // ================== pair match ================
        FIND_MATCH, // chức năng tìm trận / không cần dữ liệu thêm / success hoặc failed
        CANCEL_FIND_MATCH, // chức năng hủy tìm trận / không cần dữ liệu thêm / success hoặc failed
        REQUEST_PAIR_MATCH, // hỏi user có đồng ý ghép cặp không / yes|no / thông tin user ghép cặp
        RESULT_PAIR_MATCH, // _chỉ server gửi_ / kết quả ghép cặp

        // ================== in game (room) ============
        DATA_ROOM, // dữ liệu phòng khi vừa vào phòng / id phòng / dữ liệu phòng
        CHAT_ROOM, // chat phòng / dữ liệu chat / broadcast dữ liệu chat
        LEAVE_ROOM, // thoát phòng / không cần dữ liệu thêm / success hoặc failed
        CLOSE_ROOM, // đóng phòng / chỉ server gửi type này cho client

        // ================== profile ===================
        GET_PROFILE, // xem hồ sơ cá nhân / email / dữ liệu user
        EDIT_PROFILE, // chỉnh thông tin cá nhân / thông tin mới / success hoặc failed
        CHANGE_PASSWORD, // đổi mật khẩu / oldHash,newHash / success hoặc failed

        // ================== game wrapper ==============
        GAME_EVENT, // gói sự kiện game: GAME_EVENT;{SUB_TYPE};...

        // ================== caro game (SUB_TYPE) ======
        START, // server broadcast bắt đầu game: GAME_EVENT;START;turnLimit;matchLimit
        MOVE,  // đánh: GAME_EVENT;MOVE;x;y  | server broadcast: GAME_EVENT;MOVE;x;y;email
        UNDO, // yêu cầu đánh lại: GAME_EVENT;UNDO
        UNDO_ACCEPT, // đồng ý/không đồng ý undo: GAME_EVENT;UNDO_ACCEPT;yes|no
        NEW_GAME, // yêu cầu ván mới: GAME_EVENT;NEW_GAME
        NEW_GAME_ACCEPT, // đồng ý/không đồng ý ván mới: GAME_EVENT;NEW_GAME_ACCEPT;yes|no
        SURRENDER, // đầu hàng: GAME_EVENT;SURRENDER
        WIN, // server broadcast: GAME_EVENT;WIN;email | hoặc null nếu hoà/hết giờ match

        TURN_TICK, // server broadcast: GAME_EVENT;TURN_TICK;value
        TURN_TIMER_END, // server broadcast: GAME_EVENT;TURN_TIMER_END;winnerEmail
        MATCH_TICK, // server broadcast: GAME_EVENT;MATCH_TICK;value
        MATCH_TIMER_END, // server broadcast: GAME_EVENT;MATCH_TIMER_END

        // ================== system ====================
        UNKNOW_TYPE, // khi parse type lỗi/không xác định
        EXIT // tắt game / không cần dữ liệu thêm / broadcast thoát game
    }

    // https://stackoverflow.com/a/6667365
    public static Type getType(String typeName) {
        Type result = Type.UNKNOW_TYPE;
        try {
            result = Enum.valueOf(StreamData.Type.class, typeName);
        } catch (Exception e) {
            System.err.println("Unknow type: " + e.getMessage());
        }
        return result;
    }

    public static Type getTypeFromData(String data) {
        String typeStr = data.split(";")[0];
        return getType(typeStr);
    }
}
