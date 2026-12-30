<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | Tiếng Việt | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#yêu-cầu"><img src="docs/images/badge-android.svg" alt="Android 12 trở lên"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="Giấy phép: GPL-3.0"></a>
  <a href="#hệ-điều-hành-được-hỗ-trợ"><img src="docs/images/badge-status.svg" alt="Trạng thái: beta"></a>
  <a href="#quyền-riêng-tư"><img src="docs/images/badge-tracking.svg" alt="Quảng cáo và phân tích: không có"></a>
  <img src="docs/images/badge-languages.svg" alt="Ngôn ngữ: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="Phiên bản mới nhất"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="Lượt tải"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="Số sao"></a>
</p>

*Bài viết này được dịch bằng AI và chưa được người bản ngữ kiểm tra. Rất mong nhận được góp ý chỉnh sửa.*

**LinkSweeper kiểm tra thông tin theo dõi trong liên kết khi bạn sao chép. Chỉ cần một lần chạm để thay bằng liên kết sạch.** Miễn phí, mã nguồn mở, việc kiểm tra diễn ra trên điện thoại của bạn.

**Lưu ý:** ứng dụng chỉ xóa tham số theo dõi khỏi liên kết. Ứng dụng không che giấu danh tính hay địa chỉ IP của bạn và không giúp vượt qua việc chặn trang web.

Nhiều ứng dụng gắn thêm mã vào liên kết bạn chia sẻ. Nền tảng có thể dựa vào đó để biết ai đã gửi và ai đã mở liên kết. Khi bạn sao chép một liên kết như vậy, một thẻ hiện ở phía trên màn hình, liệt kê các tham số tìm thấy và mục đích có thể có của chúng. Bạn quyết định có thay hay không.

```
Trước  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
Sau    https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="Thẻ hiện ra sau khi sao chép liên kết">
  <img src="docs/images/stats.png" width="30%" alt="Thống kê theo ngày, loại và nền tảng">
  <img src="docs/images/styles.png" width="30%" alt="Các kiểu giao diện">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="Kéo giọt nước trên thanh kính lỏng">

**Mới trong 0.2.0:** biến liên kết sạch thành mã QR, từ thẻ hoặc lịch sử, để người khác quét. Mã được tạo trên điện thoại của bạn và có thể lưu hoặc chia sẻ.

<img src="docs/images/qr.png" width="75%" alt="Liên kết sạch dưới dạng mã QR">

## Tính năng

- **Hoạt động ngay khi bạn sao chép.** Không cần mở menu chia sẻ hay dán liên kết vào ứng dụng khác.
- **Không làm phiền.** Nếu không có liên kết hoặc không có gì để xóa, sẽ không có gì hiện ra, trừ khi địa chỉ có vẻ nguy hiểm hoặc không đọc được mã chia sẻ.
- **Giải thích trước khi thay đổi.** Bộ nhớ tạm chỉ thay đổi khi bạn chạm nút. Bạn có thể chọn những nền tảng được làm sạch mà không cần hỏi, và hoàn tác ngay lập tức.
- **Tìm được liên kết nằm giữa đoạn văn**, kể cả khi không có `https://`.
- **Mọi thứ ở lại trên điện thoại.** Văn bản đã sao chép không được gửi đi đâu. Không quảng cáo, không tài khoản, không phân tích.

32 nền tảng có quy tắc riêng, trong đó có YouTube, Instagram, TikTok, Reddit và Amazon. Hơn 150 trang khác dùng quy tắc của [ClearURLs](https://github.com/ClearURLs/Rules). [Danh sách đầy đủ (tiếng Anh)](docs/PLATFORMS.md)

**Giới hạn:** không bộ quy tắc nào tìm được mọi kiểu theo dõi, và một số liên kết có thể không mở được khi thiếu tham số.

## Hệ điều hành được hỗ trợ

| Hệ điều hành | Trạng thái | Tải xuống |
| --- | --- | --- |
| Android 12 trở lên | Được hỗ trợ (beta) | APK tại [Releases](https://github.com/vespernox898/LinkSweeper/releases) |
| LineageOS dựa trên Android 12 trở lên | Được hỗ trợ (beta) | Cùng tệp APK |
| Windows | Đã có kế hoạch, chưa phát hành | Không có |
| iPhone và iPad | Đã có kế hoạch, chưa phát hành | Không có |
| HarmonyOS | Đã có kế hoạch, chưa hỗ trợ | Không có |

Nếu có gì không hoạt động, hãy mở một issue.

## Yêu cầu

- Android 12 trở lên.
- [Shizuku](https://shizuku.rikka.app/) hoặc dịch vụ tương thích, vì Android không cho ứng dụng thông thường đọc bộ nhớ tạm khi chạy nền. Shizuku miễn phí và không cần root, nhưng thường phải khởi động lại Shizuku sau mỗi lần khởi động lại điện thoại. Nếu điện thoại đã có root, bạn có thể dùng root thay thế.
- Sự đồng ý của bạn khi mở lần đầu và quyền hiển thị trên các ứng dụng khác.

Giao diện ứng dụng chưa có tiếng Việt, bạn có thể dùng tiếng Anh.

## Quyền riêng tư

Ứng dụng chỉ kết nối mạng khi bạn chạm vào một nút, hoặc khi đến giờ cập nhật quy tắc mà bạn đã bật. Mọi địa chỉ được liệt kê trong [bản tiếng Anh](README.md#privacy).

Sau khi sao chép, Android có thể báo rằng văn bản đã được dán vào “Shell”. Đó là LinkSweeper đang kiểm tra xem có liên kết hay không.

[Mô tả mọi tính năng (tiếng Anh)](docs/FEATURES.md)

## Cài đặt và kiểm tra

Chỉ cài ứng dụng từ kho này và kiểm tra chữ ký bằng `apksigner verify --print-certs`. SHA-256 của chứng chỉ chính thức:

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

Phần mềm được cung cấp nguyên trạng, không kèm bất kỳ bảo đảm nào: [DISCLAIMER.md](DISCLAIMER.md). Giấy phép: GPL-3.0-only, [LICENSE](LICENSE).
