# Đánh giá tiến độ và đề xuất issue tiếp theo

> Ngày đánh giá: 03/12/2026 · Nhánh: `dev` tại commit `5a61b9a` (sau khi merge PR #11)
> Đối chiếu với: đề bài *Project 02 – Expense Management Application* và *Rubric Assessment – Final Project*.
>
> **Cập nhật 03/12/2026 (lần 1):** bước 0 xong trong 6 commit `8fe46f3`…`205f299`, **đã push lên `origin/dev`**.
>
> **Cập nhật 03/12/2026 (lần 2):** issue **#12 Ngân sách** xong trong 4 commit `e9b3280`…`5c62a35`, **đã merge vào `dev`** qua PR #13.
>
> **Cập nhật 03/12/2026 (lần 3):** đối chiếu #4 Danh mục và #6 Thẻ với nội dung issue. Mọi điều kiện đều đã có trong code. Đã thêm 3 test cho phần minh chứng còn thiếu, `RepositoryTest` chạy trên điện thoại: **13/13 qua** (commit `054b2ab`, đã lên `dev`). Còn thiếu ảnh chụp màn hình.
>
> **Cập nhật 03/12/2026 (lần 4):** issue **#9 Tổng quan** xong phần code trong 2 commit `9a06937`, `f15c773` trên nhánh `feat/dashboard` (**chưa push**). Đã kiểm tra bằng ảnh chụp trên điện thoại. `NavigationTest` chưa chạy được vì MIUI chặn bấm tự động.
>
> **Cập nhật 03/12/2026 (lần 5):** #9 Tổng quan **đã merge vào `dev`** qua PR #14. **Báo cáo & biểu đồ** xong phần code trên nhánh `feat/report` (**chưa commit**): tab Báo cáo theo tháng, 3 biểu đồ MPAndroidChart, xuất CSV/PDF và gửi qua bảng chia sẻ. `MonthReportTest` 3/3 qua, đã kiểm tra tay trên điện thoại.
>
> **Cập nhật 03/12/2026 (lần 6):** Báo cáo & biểu đồ **đã merge vào `dev`** qua PR #15. Làm nốt nhóm 3 trên nhánh `feat/report-insights` (**chưa push**): biểu đồ chi theo tuần, gợi ý mức chi mỗi ngày để giữ ngân sách, nhận xét tài chính trong tab Báo cáo và file PDF. **Nhóm 3 (Ngân sách, Thống kê & báo cáo) là nhóm đầu tiên xong hết.**
>
> **Cập nhật 03/12/2026 (lần 7):** phần làm nốt nhóm 3 **đã merge vào `dev`** qua PR #16. Làm màn hình **Cài đặt** trên nhánh `feat/settings`: chế độ màu Theo máy/Sáng/Tối và khóa ứng dụng bằng vân tay/khuôn mặt/mã khóa máy. Đã kiểm tra tay trên điện thoại. Sau đó **đã merge vào `dev`** qua PR #19.
>
> **Cập nhật 04/12/2026 (lần 8):** tiếp tục trên `feat/settings` (đã commit `e64c9dd`…`c24ed0b`): **Sao lưu & khôi phục** trong Cài đặt, và **Nợ & khoản vay** (màn hình Khoản vay, lãi gợi ý, lịch sử trả, nhắc hạn trả). Database lên **version 3** (thêm bảng `debts`, `debt_payments` bằng AutoMigration 2→3). Trên điện thoại: dữ liệu thật đã lên v3 không lỗi, `DebtRepositoryTest`, `DebtReminderTest`, `DatabaseBackupTest`, `MigrationTest` đều qua.
>
> **Cập nhật 04/12/2026 (lần 9):** vẫn trên `feat/settings` (**chưa commit**): **Nhắc thanh toán định kỳ** (#18), **chọn màu chủ đạo** trong Cài đặt, **xuất toàn bộ giao dịch** ra CSV. Database lên **version 4** (thêm bảng `reminders`, AutoMigration 3→4). Trên điện thoại: dữ liệu thật đã lên v4 không lỗi, 26 test trên máy (`ReminderRepositoryTest`, `DailyReminderTest`, `DebtRepositoryTest`, `DatabaseBackupTest`, `MigrationTest`, `RepositoryTest`) đều qua. Đã test tay: lời nhắc và "Đã thanh toán", màu chủ đạo ở chế độ sáng và tối, xuất toàn bộ mở bằng Excel.
>
> **Cập nhật 04/12/2026 (lần 10):** nhánh trước đã merge vào `dev` qua PR #20. Làm **đăng nhập Firebase** trên nhánh `feat/firebase-auth` (đã commit `63688b2`, chưa PR): email + mật khẩu và số điện thoại + OTP, mục **Tài khoản** trong Cài đặt. Chưa đồng bộ dữ liệu, không đổi database. Xem mục 5, bước 8.
>
> **Cập nhật 04/12/2026 (lần 11):** đăng nhập đã merge qua PR #21, #22. Làm **đồng bộ dữ liệu lên Firestore** trên nhánh `feat/firestore-sync` (**chưa commit**): nút "Đồng bộ ngay" trong Cài đặt → Tài khoản, tự đồng bộ khi mở app và ngay sau khi đăng nhập. Không đổi database. Xem mục 5, bước 9.
>
> **Cập nhật 04/12/2026 (lần 12):** đồng bộ đã merge qua PR #23, #25. Partner xong **#7 Gợi ý danh mục** và **#8 Đa tiền tệ** (PR #24, đã merge): gợi ý danh mục theo từ khóa trong ghi chú; nhập giao dịch bằng 8 loại tiền, tỷ giá tự tải mỗi ngày; chọn tiền tệ hiển thị trong Cài đặt. Database lên **version 5** (thêm bảng `exchange_rates`, AutoMigration 4→5). Trên `dev`: build, lint, 37 unit test đều qua. Xem mục 2 và mục 3.
>
> **Cập nhật 04/12/2026 (lần 13):** **chế độ offline** làm thẳng trên `dev` (**chưa commit**): `CloudSync.syncWheneverOnline` theo dõi mạng, đồng bộ khi mở app nếu có mạng và tự đồng bộ lại mỗi khi có mạng trở lại. Trên điện thoại: dữ liệu thật lên v5 không lỗi (số dòng giữ nguyên, tải được 8 tỷ giá); tắt Wi-Fi và 4G rồi mở app thì không đồng bộ, bật lại thì tự đồng bộ; `MigrationTest` (2), `RepositoryTest` (14), `SyncStoreTest` (4) đều qua.
>
> **Cập nhật 04/12/2026 (lần 14):** làm **ngân sách chung** trên nhánh `feat/shared-budget` (tạo từ `dev`, **chưa commit**): Thêm → Ngân sách chung; tạo ngân sách tháng, mời bằng mã, mọi thành viên thấy số đã chi, thêm/xóa khoản chi, cảnh báo 80%/100%. Lưu trên Firestore, rule ở `firestore.rules` (đã publish). Trên điện thoại: `SharedBudgetRepositoryTest` qua với Firestore thật (cả phần rule chặn). Xem mục 5, bước 10.
>
> **Cập nhật 04/12/2026 (lần 15):** ngân sách chung đã merge (PR #26). Làm **trợ lý chi tiêu (chatbot)** trên nhánh `feat/chatbot` (**chưa commit**): Thêm → Trợ lý chi tiêu; hỏi bằng tiếng Việt (có dấu hay không đều được) về chi tiêu, thu nhập, số dư, danh mục tốn nhất, so với tháng trước, ngân sách, khoản vay, lời khuyên; trả lời từ dữ liệu trên máy, không cần mạng hay API key. Không đổi database. Xem mục 5, bước 11.
>
> **Cập nhật 05/12/2026 (lần 17):** nhóm chia tiền đã merge (PR #28). **#5 của partner** được chuyển sang lớp dữ liệu của `dev` ngay trên nhánh `feat/transaction-management` (merge `dev` vào, **chưa commit**): bấm giao dịch xem chi tiết, sửa (cả thẻ, ngày), xóa mềm để đồng bộ, chọn ngày khi thêm, tìm theo ghi chú/danh mục, lọc theo ngày/loại/danh mục/thẻ, sắp xếp, thẻ tổng thu/chi/số dư theo bộ lọc. Đã bấm thử trên máy.
>
> **Cập nhật 04/12/2026 (lần 16):** chatbot đã merge (PR #27). Làm **Nhóm/chia tiền** trên nhánh `feat/group-split` (**chưa commit**): Thêm → Nhóm; tạo nhóm, mời bằng mã, ghi ai trả và chia đều cho ai, xem mỗi người còn nợ bao nhiêu, gợi ý "ai trả ai" và ghi nhận đã trả. Firestore, không đổi database. Rule mới đã publish, test trên Firestore thật qua. Xem mục 5, bước 12.
>
> **Cập nhật 05/12/2026 (lần 18):** nhánh `feat/voice-input-and-fixes` (tạo từ `dev`, **chưa commit**): **nhập bằng giọng nói** (mục 6). Sửa thêm: màn Lọc mở hết chiều cao nên thấy ngay hai nút dưới; bật "Xem mục đã ẩn" phải mở khóa (vân tay/mã PIN) nếu máy có khóa màn hình, và tự tắt khi rời app; ở tab Giao dịch phần thẻ tổng, ô tìm, thanh lọc cuộn đi khi kéo danh sách (kéo xuống thì hiện lại), nên màn ngang có chỗ cho danh sách.
>
> **Cập nhật 05/12/2026 (lần 19):** nhánh `feat/multilanguage` (tạo từ `dev` sau PR #31, **chưa commit**): **đa ngôn ngữ Việt/Anh** (mục 6), mục cuối của phần II. Chọn ở Cài đặt → Ngôn ngữ. Chuyển hết chữ viết thẳng trong layout và Java (màn Danh mục, Thẻ, lỗi của repository, câu trả lời của chatbot…) vào `strings.xml`, thêm `values-en/strings.xml`; tên danh mục mặc định đổi trong DB theo ngôn ngữ (không đổi `updatedAt`, danh mục không đồng bộ lên Firestore). Test trên máy: RepositoryTest, DebtRepositoryTest so lỗi bằng `getString` nên chạy được ở cả hai ngôn ngữ. Chatbot nói được tiếng Anh; `ChatBotTest` chuyển lên chạy trên máy (đọc `strings.xml`), giữ nguyên 4 test tiếng Việt cũ, thêm test tiếng Anh. Sửa luôn lỗi cũ: "So với tháng trước thế nào?" trước đây bị hiểu là hỏi về tháng trước.
>
> Các mục đã xong được đánh dấu ✅ bên dưới.

## 0. Tóm tắt nhanh

| | |
|---|---|
| **Build** | ✅ Build, unit test và lint đều qua trên `dev`. `RepositoryTest` chạy trên điện thoại thật: **13/13 qua**. Chưa chạy đủ `connectedAndroidTest`. |
| **Nguyên nhân cũ** | Merge PR #11 ghi đè `AppDatabase`, `MainActivity`, `activity_main.xml`. ✅ Đã gộp về một lớp dữ liệu và khôi phục bottom navigation. |
| **Chức năng** | Có: thêm giao dịch (tiền `long`, không crash khi nhập sai), quản lý danh mục, gắn thẻ và lọc theo thẻ, khung 5 tab, **ngân sách theo tháng có cảnh báo 80%/100% và thông báo Android**, **tab Tổng quan**, **tab Báo cáo có biểu đồ ngày/tuần/6 tháng, nhận xét tài chính, xuất CSV/PDF**, **gợi ý mức chi mỗi ngày trên ngân sách**, **màn hình Cài đặt: chế độ Sáng/Tối/Theo máy, khóa ứng dụng, sao lưu & khôi phục**, **Nợ & khoản vay có lãi gợi ý, lịch sử trả, nhắc hạn trả**, **nhắc thanh toán định kỳ**, **màu chủ đạo**, **xuất toàn bộ giao dịch** (đã merge, PR #20), **đăng nhập Firebase bằng email/mật khẩu và số điện thoại OTP** (PR #21, #22), **đồng bộ dữ liệu giữa các máy qua Firestore** (PR #23, #25), **gợi ý danh mục** và **nhiều tiền tệ, tỷ giá tự cập nhật** (partner, PR #24), **chế độ offline tự đồng bộ lại khi có mạng**, **ngân sách chung với gia đình, bạn bè** (PR #26), **trợ lý chi tiêu (chatbot)** (PR #27), **nhóm chia tiền** (PR #28), **xem, sửa, xóa, tìm kiếm, lọc giao dịch** (#5, PR #29, #30), **ẩn/hiện giao dịch riêng tư**, **nhập bằng giọng nói** (PR #31), **đa ngôn ngữ Việt/Anh** (`feat/multilanguage`, chưa commit). Phần II xong **27/27 mục** (27 ✅, 0 🟡, 0 ❌). |
| **Làm gì ngay** | 1) Thử Thêm → Nhóm với tài khoản thứ hai, rồi commit + push `feat/group-split`, mở PR vào `dev` (bước 12). Hỏi thử vài câu trong Thêm → Trợ lý chi tiêu (bước 11). Thử ngân sách chung với tài khoản thứ hai (bước 10). Thử tay thêm giao dịch USD và đổi tiền tệ hiển thị (bản v5 đã cài trên điện thoại). 2) Test đồng bộ với máy thứ hai (bước 9, mục 3). **Nhắc partner:** code mới **không được xóa cứng** dòng nào (chỉ `isDeleted = true` và cập nhật `updatedAt`). 3) Gửi partner các góp ý nhỏ cho #7, #8 (mục 2). 4) Các việc cũ còn treo: chụp minh chứng và đóng #4, #6, #12, #2, #7, #8; đóng #9 nếu PR #14 chưa đóng. |
| **Issue tiếp theo của bạn** | Phần II đã xong. Nên làm tiếp: viết báo cáo, tập vấn đáp phần mình làm; phần III chỉ khi còn thời gian. |

---

## 1. Rubric chấm gì

| Tiêu chí | Điểm | Điều cần nhớ |
|---|---|---|
| Hình thức báo cáo | 1.5 | Bố cục, mục lục, danh mục hình/bảng, trích dẫn, ≤ 3 lỗi chính tả. |
| Nội dung báo cáo | 1.5 | Bị trừ 25–100% nếu viết bằng Google Translate/ChatGPT hoặc làm cho có. |
| Giao diện app | 2.0 | Đẹp, bố cục hợp lý, màu hài hòa. |
| **Chức năng app** | **5.0** | Mức 3–5 điểm: **hơn một nửa** chức năng xong. Mức 5–7: **tất cả** chức năng xong, ít lỗi. |
| Vấn đáp | trừ 20–100% | Mỗi người phải giải thích được code mình làm. **Chia việc không đều bị trừ điểm** (ví dụ một người code, một người viết báo cáo). |

**Hệ quả:** phần Chức năng nặng nhất. Mục tiêu tối thiểu là làm xong **hơn một nửa** nhóm chức năng cơ bản ở mục II của đề. Cả hai người đều phải code, và phải có phần mình hiểu rõ để trả lời vấn đáp.

---

## 2. Trạng thái các issue trên GitHub

> Repo là private nên mình không đọc được nội dung issue. Bảng dưới dựa vào ảnh chụp danh sách issue và code thật trên `dev`.

| Issue | Trên GitHub | Thực tế trong code | Ghi chú |
|---|---|---|---|
| 2 issue đã đóng | Closed | Khung giao diện + điều hướng (bottom nav, `Screen`, `UiStateView`) và lưu trữ cục bộ (Room, PR #10) | ✅ Khung điều hướng đã khôi phục (`23d2eef`). |
| #2 Thiết kế mô hình dữ liệu | Open | `docs/data-model.md` đã viết đầy đủ | ✅ Code đã theo tài liệu và đã có trên `dev`. **Đóng được.** |
| #4 Quản lý danh mục | Đang làm | Có màn hình thêm/sửa/xóa, khi xóa thì chuyển giao dịch sang danh mục "Khác" | ✅ Đủ 6/6 điều kiện, có test cho từng điều kiện (xem bảng minh chứng bên dưới). **Còn thiếu ảnh chụp**, rồi đóng. |
| #5 Xem, sửa, xóa, tìm kiếm giao dịch | Partner viết, đã chuyển sang lớp dữ liệu của `dev` | Trên `feat/transaction-management`, chưa commit | ✅ Chi tiết, sửa (cả thẻ, ngày), xóa mềm, tìm kiếm, lọc ngày/loại/danh mục/thẻ, sắp xếp, tổng theo bộ lọc. `TransactionListProcessorTest` 4 test. Sửa xong có gọi `BudgetNotifier.checkAfterSave`. Đã bấm thử trên máy. |
| #6 Gắn thẻ và lọc theo thẻ | Đang làm | Có bottom sheet chọn thẻ, chip lọc, gỡ thẻ khỏi giao dịch | ✅ Đủ 7/7 điều kiện, có test (xem bảng minh chứng bên dưới). **Còn thiếu ảnh chụp**, rồi đóng. Gắn thẻ cho giao dịch đã có qua màn hình sửa của #5. |
| #12 Ngân sách và cảnh báo vượt mức | Open (bạn) | Đã merge vào `dev` (PR #13) | ✅ Code xong, `RepositoryTest` qua. Còn test tay, rồi tự đóng #12 (merge vào `dev` không tự đóng issue). |

### Minh chứng cho #4 và #6

Kết quả `RepositoryTest` trên Xiaomi 2201117TG: **13/13 qua**.

| Issue | Điều kiện | Test |
|---|---|---|
| #4 | Danh mục mặc định thu/chi | `defaultCategoriesAreCreatedWithTheDatabase` (10 danh mục chi, 5 danh mục thu) |
| #4 | Tạo, đổi tên | `categoryAddRenameAndDuplicateName` |
| #4 | Trùng tên trong cùng loại bị chặn, khác loại thì được | `categoryAddRenameAndDuplicateName`, `categoryNameOnlyHasToBeUniqueWithinItsType` |
| #4 | Tên trống bị chặn (khi tạo và khi đổi tên) | `emptyCategoryAndTagNamesAreRejected` |
| #4 | Không sửa/xóa được danh mục mặc định | `defaultCategoryCannotBeChanged` |
| #4 | Xóa danh mục đang dùng: giao dịch chuyển sang "Khác", tổng chi giữ nguyên | `deletingCategoryInUseMovesTransactionsAndDeletesBudgets` |
| #6 | Tạo thẻ, chặn tên trùng | `tagsAreSavedWithTransactionAndDeletingATagKeepsTheTransaction` |
| #6 | Chặn tên trống | `emptyCategoryAndTagNamesAreRejected` |
| #6 | Nhiều thẻ trên một giao dịch, lọc theo thẻ, bỏ thẻ mà giữ giao dịch | `transactionWithSeveralTagsCanBeFilteredAndUntagged` |
| #6 | Xóa thẻ, giữ giao dịch | `tagsAreSavedWithTransactionAndDeletingATagKeepsTheTransaction` |

**Ảnh cần chụp (chưa có):**
- [ ] Màn hình Danh mục ở 2 tab, lỗi khi nhập tên trùng, hộp thoại xóa danh mục đang được dùng.
- [ ] Một giao dịch có nhiều thẻ, danh sách đang lọc theo thẻ.
- [ ] Mở lại app sau khi tắt hẳn: thẻ vẫn còn trên giao dịch.

Test chỉ kiểm tra tầng dữ liệu. Phần giao diện (bấm dấu × trên chip, hàng chip lọc) thì chỉ có ảnh chụp mới chứng minh được.
| #7 Gợi ý danh mục từ nội dung | Open (partner) | Đã merge vào `dev` (PR #24) | ✅ `CategorySuggester`: bỏ dấu, khớp nguyên từ theo từ khóa của từng danh mục mặc định, danh mục tự tạo khớp theo tên; chỉ xét đúng loại thu/chi; chọn tay thì không tự đổi nữa. `CategorySuggesterTest` qua. **Góp ý:** vài từ khóa một chữ trùng từ thường dùng nên gợi ý sai ("vo" khớp "vợ", "be" khớp "bé", "dau" khớp "đầu", "dien" khớp "điện thoại", "son" khớp tên "Sơn"); nên chỉ giữ cụm từ. Còn đóng issue. |
| #8 Nhiều loại tiền tệ, cập nhật tỷ giá | Open (partner) | Đã merge vào `dev` (PR #24) | ✅ 8 loại tiền (VND, USD, EUR, JPY, GBP, KRW, SGD, THB). Bảng `exchange_rates` (database v5), tải từ open.er-api.com khi tỷ giá cũ hơn 24 giờ hoặc bấm cập nhật; thiếu tỷ giá thì không cho lưu (không coi là 1:1). Giao dịch lưu `amount` theo tiền gốc và `amountVnd` đã quy đổi; Tổng quan, Ngân sách, Báo cáo, PDF hiển thị theo tiền tệ chọn trong Cài đặt. `ExchangeRateRepositoryTest`, `MoneyUtilsTest`, `MigrationTest` (4→5) có sẵn. **Góp ý:** ghi nguồn "ExchangeRate-API" trong Cài đặt (điều khoản của API yêu cầu); khoảng 10 chữ viết cứng trong layout giao dịch nên chuyển vào `strings.xml` trước #17. Còn đóng issue. |
| #9 Màn hình Tổng quan | Open (bạn) | Đã merge vào `dev` (PR #14) | ✅ Code xong (xem mục 5, bước 2). Đã kiểm tra bằng ảnh chụp trên máy thật. Còn tự đóng #9 nếu PR chưa đóng nó. |
| Báo cáo & biểu đồ | Bạn (kiểm tra đã tạo issue chưa) | Đã merge vào `dev` (PR #15, #16) | ✅ Xong (xem mục 5, bước 3 và 4). `MonthReportTest`, `BudgetProgressTest` qua, đã kiểm tra tay trên máy thật. Còn đóng issue. |
| Cài đặt & bảo mật | **Chưa tạo** (bạn) | Chế độ màu, khóa app đã merge (PR #19). Sao lưu/khôi phục đã commit trên `feat/settings`. Màu chủ đạo, xuất toàn bộ chưa commit | ✅ Xong (xem mục 5, bước 5, 6, 7). |
| Nợ & khoản vay | **Chưa tạo** (bạn) | Đã commit trên `feat/settings`, chưa push | ✅ Xong (xem mục 5, bước 6). Database version 3. |
| #18 Nhắc thanh toán định kỳ | Open (bạn) | Trên `feat/settings`, chưa commit | ✅ Xong (xem mục 5, bước 7). Database version 4. Chỉ nhắc bằng thông báo trong app. |

---

## 3. Đối chiếu với đề bài

Ký hiệu: ✅ xong · 🟡 một phần · ❌ chưa có

### II. Chức năng cơ bản

| # | Yêu cầu trong đề | Trạng thái | Bằng chứng / còn thiếu |
|---|---|---|---|
| 1 | Nhập thu/chi có số tiền và mô tả | ✅ | `AddEditTransactionActivity` có, tiền lưu `long`, chọn ngày, sửa và xóa (#5). |
| 1 | Phân loại theo danh mục, tạo danh mục riêng | ✅ | `CategoryActivity`, mở từ tab Thêm. Chưa chọn icon/màu cho danh mục tự tạo. |
| 1 | Gắn thẻ (du lịch, công việc…) | ✅ | `TagManagementBottomSheet` chọn nhiều thẻ, lọc ở tab Giao dịch, bỏ thẻ bằng dấu × trên chip. Gắn thẻ cho giao dịch đã có qua màn hình sửa (#5). |
| 1 | Tự gợi ý danh mục từ nội dung | ✅ | Issue #7, PR #24. Gõ ghi chú thì app tự chọn danh mục và hiện chip "Gợi ý: …". Xem mục 2. |
| 1 | Nhiều tiền tệ, tỷ giá tự cập nhật | ✅ | Issue #8, PR #24. Nhập bằng 8 loại tiền, tỷ giá tải mỗi ngày và lưu lại dùng khi offline, chọn tiền tệ hiển thị trong Cài đặt. Xem mục 2. |
| 2 | Nợ & khoản vay: lãi suất, lịch sử trả, nhắc hạn | ✅ | `feat/settings`. Màn hình Khoản vay (tab Thêm): đi vay/cho vay, lãi suất %/năm, hạn trả; trả nợ/thu nợ có **lãi gợi ý** theo lãi đơn (mục 7.3 tài liệu), tiền lãi tự thành giao dịch "Lãi vay"/"Lãi cho vay", tiền gốc không tính vào thu chi; **lịch sử trả** từng lần; quá hạn hiện chữ đỏ; **thông báo mỗi sáng 8h** khi có khoản còn ≤ 3 ngày đến hạn hoặc đã quá hạn. |
| 3 | Ngân sách theo danh mục, tính số còn lại | ✅ | Issue #12, đã merge vào `dev` (PR #13). Tab Ngân sách: chọn tháng, ngân sách tổng tháng hoặc theo danh mục, thanh tiến độ, số còn lại, thêm/sửa/xóa. Tab Tổng quan (#9) cũng hiện các ngân sách ≥ 80%. |
| 3 | Cảnh báo khi gần/vượt ngân sách | ✅ | Issue #12, đã merge. Thanh tiến độ đổi màu cam ở 80%, đỏ ở 100%. Thông báo Android khi một khoản chi vừa đẩy ngân sách qua ngưỡng, bấm vào mở tab Ngân sách. Sửa giao dịch cũng báo (#5); xóa thì không cần. |
| 3 | Đề xuất điều chỉnh chi tiêu để giữ ngân sách | ✅ | `feat/report-insights`. Thẻ ngân sách tháng hiện tại có dòng "Nên chi tối đa X ₫/ngày đến hết tháng" (số còn lại ÷ số ngày còn lại, tính cả hôm nay), hết hạn mức thì "nên tạm dừng chi". Thông báo cảnh báo cũng có dòng này khi kéo ra. |
| 3 | Biểu đồ thu/chi theo ngày/tuần/tháng, so sánh tháng | ✅ | Tab Báo cáo, dùng MPAndroidChart: biểu đồ tròn chi theo danh mục; cột chi trong tháng có nút **Theo ngày / Theo tuần** (`feat/report-insights`); cột nhóm thu/chi **6 tháng** gần nhất. Tuần tính theo khối 7 ngày từ ngày 1 (1–7, 8–14, …), không theo tuần lịch thứ Hai–Chủ nhật. |
| 3 | Báo cáo tháng, xuất PDF/Excel, gửi email | ✅ | Tab Báo cáo chọn được tháng bất kỳ, có tổng thu/chi/số dư. Nút "Xuất CSV" (UTF-8 có BOM, Excel mở không lỗi font) và "Xuất PDF" (A4, tự sang trang) mở bảng chia sẻ để gửi qua Gmail, Drive, Zalo… Giao dịch đã ẩn không có trong file xuất. |
| 3 | Nhận xét, gợi ý cải thiện tài chính dựa trên thu chi | ✅ | `feat/report-insights`. Thẻ "Nhận xét" ở tab Báo cáo và mục "Nhận xét" trong PDF: chi tăng/giảm bao nhiêu % so với tháng trước, danh mục tăng chi nhiều nhất, tỷ lệ để dành so với mức 20% (hoặc cảnh báo chi nhiều hơn thu, kèm gợi ý giảm ở danh mục chi nhiều nhất). Quy tắc cố định, không dùng AI. |
| 4 | Nhắc thanh toán định kỳ (thông báo/email/SMS) | ✅ | #18, `feat/settings`. Màn hình Nhắc thanh toán (tab Thêm): hóa đơn, thẻ tín dụng, trả góp; số tiền dự kiến, danh mục, ngày đến hạn, lặp Không/Hằng tháng/Hằng năm. **Thông báo mỗi sáng 8h** cho khoản còn ≤ 3 ngày đến hạn hoặc quá hạn. Bấm **"Đã thanh toán"** → nhập số tiền thật → tạo khoản chi, lời nhắc chuyển sang kỳ sau (hoặc tắt nếu không lặp), có kiểm tra ngân sách. **Chưa có email/SMS** vì cần tài khoản có địa chỉ (đăng nhập Firebase). |
| 5 | Đồng bộ Google/Firebase | ✅ | Đăng nhập (bước 8, PR #21, #22) và **đồng bộ dữ liệu** qua Firestore (bước 9, PR #23, #25): đăng nhập cùng tài khoản trên hai máy thì giao dịch, danh mục, thẻ, ngân sách, khoản vay, lời nhắc giống nhau; sửa/xóa ở máy nào cũng sang máy kia, bản sửa sau thắng. **Chưa có issue.** |
| 5 | Xuất dữ liệu PDF/Excel | ✅ | Tab Báo cáo xuất **từng tháng** ra CSV/PDF. Cài đặt → Dữ liệu → **"Xuất toàn bộ giao dịch ra Excel (CSV)"** xuất mọi giao dịch từ trước tới nay (cùng định dạng, bỏ giao dịch đã ẩn). Khoản vay, ngân sách, lời nhắc không có trong file này; muốn mang hết dữ liệu thì dùng Sao lưu (nhóm 8). |
| 5 | Chế độ offline | ✅ | Room lưu trên máy nên mọi chức năng dùng được khi mất mạng. `CloudSync.syncWheneverOnline` (gọi trong `ExpenseApp`) đồng bộ khi mở app nếu có mạng và tự đồng bộ lại khi có mạng trở lại, nên dữ liệu nhập lúc offline tự lên mây. Đã thử trên điện thoại bằng cách tắt/bật Wi-Fi và 4G. Giới hạn: Wi-Fi có kết nối nhưng không ra internet thì lần đó thất bại, chờ lần có mạng sau hoặc bấm Đồng bộ ngay. |
| 6 | Chọn theme và màu theo sở thích | ✅ | `feat/settings`. Cài đặt → Màu chủ đạo: Xanh ngọc (mặc định), Xanh dương, Tím, Cam, Hồng, mỗi màu có bản sáng/tối riêng; áp dụng ngay cho mọi màn hình, nút, thanh điều hướng, thanh ngân sách. Kết hợp với Sáng/Tối/Theo máy. |
| 6 | Dark mode | ✅ | `feat/settings`. Cài đặt → Giao diện: Theo máy / Sáng / Tối, áp dụng ngay, mở lại app vẫn giữ. |
| 6 | Đa ngôn ngữ (Việt, Anh) | ✅ | `feat/multilanguage`. Cài đặt → Ngôn ngữ: Theo máy / Tiếng Việt / English (Android lưu lựa chọn, đổi là các màn hình vẽ lại ngay; Android 13 còn hiện trong Cài đặt máy → Ứng dụng → Ngôn ngữ). Mọi chữ trong layout và Java đã vào `strings.xml`, bản tiếng Anh ở `values-en/` (505 chuỗi). Tên danh mục mặc định đổi theo ngôn ngữ, nên báo cáo, ngân sách, file xuất cũng theo. Thông báo lỗi khi lưu cũng dịch. Nhập bằng giọng nói nghe theo ngôn ngữ của app, hiểu "50 thousand". Chatbot hiểu và trả lời theo ngôn ngữ của app (mỗi ngôn ngữ một bộ từ khóa riêng, vì "nợ" bỏ dấu trùng "no" tiếng Anh). Ghi chú, thẻ do người dùng nhập giữ nguyên. |
| 6 | Nhập bằng giọng nói | ✅ | `feat/voice-input-and-fixes`. Nút "Nhập bằng giọng nói" ở màn thêm giao dịch mở màn nghe của Google (tiếng Việt, không cần quyền micro). `VoiceParser` tách số tiền và ghi chú: "ăn trưa 50 nghìn" → 50.000 ₫, ghi chú "ăn trưa"; hiểu k/nghìn/ngàn/triệu/tr/củ/trăm/tỷ, "rưỡi", "1,5 triệu", "20.000.000 đồng", cộng "2 triệu 500 nghìn". Ghi chú tự gợi ý danh mục như khi gõ. Có `VoiceParserTest`. |
| 7 | Quản lý tài chính nhóm, chia tiền | ✅ | `feat/group-split`, bước 12. Nhóm trên Firestore, mời bằng mã; ghi ai trả, chia đều cho các thành viên được chọn; số dư từng người, gợi ý ai trả ai ít lần chuyển nhất, ghi nhận đã trả. |
| 7 | Chia sẻ ngân sách với gia đình, bạn bè | ✅ | `feat/shared-budget`, bước 10. Ngân sách tháng trên Firestore, mời bằng mã qua bảng chia sẻ, thành viên cùng thêm khoản chi và thấy tiến độ, cảnh báo 80%/100%. |
| 7 | Chatbot AI | ✅ | PR #27, bước 11. Trợ lý trả lời theo từ khóa từ dữ liệu trên máy (không gọi dịch vụ AI): chi/thu/số dư theo tháng hoặc danh mục, top danh mục, so với tháng trước, ngân sách, khoản vay, lời khuyên. |
| 8 | Vân tay/Face ID, khóa app | ✅ | `feat/settings`. Cài đặt → Bảo mật: khóa bằng vân tay, khuôn mặt hoặc mã PIN/hình vẽ của máy; hỏi khi mở app và khi quay lại từ nền, nội dung bị ẩn tới khi mở khóa. Bật/tắt khóa cũng phải xác thực. |
| 8 | Xác thực OTP | ✅ | `feat/firebase-auth`. Cài đặt → Tài khoản → Đăng nhập → tab "Số điện thoại": nhập số (0912…, tự đổi sang +84), nhận mã OTP qua SMS, nhập 6 số để đăng nhập; có "Gửi lại mã". Cùng màn hình có đăng nhập/tạo tài khoản bằng email + mật khẩu và quên mật khẩu. |
| 8 | Ẩn giao dịch riêng tư | ✅ | Nút "Ẩn khỏi danh sách"/"Hiện lại" trong màn chi tiết, nút "Xem mục đã ẩn" ở tab Giao dịch (dòng đã ẩn ghi "· Đã ẩn"). Giao dịch ẩn vẫn tính vào tổng tháng, ngân sách, báo cáo. Có test `RepositoryTest`. |
| 8 | Sao lưu và khôi phục | ✅ | `feat/settings`. Cài đặt → Dữ liệu: "Sao lưu dữ liệu" tạo một file `.db` (gồm mọi thay đổi mới nhất) và mở bảng chia sẻ để gửi lên Drive, mail…; "Khôi phục" chọn file, hỏi xác nhận vì dữ liệu hiện tại bị thay, chỉ nhận bản sao lưu của app này với version không mới hơn app (bản cũ được tự nâng cấp), rồi khởi động lại app. Sao lưu lên mây tự động thuộc phần đồng bộ (nhóm 5). |

**Về tab Tổng quan (#9):** đề bài không có dòng "Tổng quan" riêng trong mục II. Màn hình này gom số liệu của nhóm 1 và nhóm 3, và là màn hình đầu tiên khi mở app, nên chủ yếu ăn điểm **Giao diện** (2 điểm) và một phần mục "Báo cáo tháng" ở trên.

### III. Chức năng mở rộng · ⏸️ làm SAU khi xong phần II

> **Cho cả hai người (nhất là partner):** đây là phần **mở rộng** của đề (mục III). Chỉ bắt đầu khi các mục ❌/🟡 của **phần II ở trên đã xong**. Rubric chỉ chấm Chức năng theo mức "hơn một nửa chức năng yêu cầu" (3–5 điểm) và "tất cả chức năng yêu cầu" (5–7 điểm), không có mục điểm cộng riêng. Nên làm phần II cho đủ và ít lỗi trước, phần III chỉ giúp nâng điểm khi phần II đã chắc. Nên hỏi lại giảng viên xem phần III có được tính vào "tất cả chức năng" không.

| Nhóm | Chức năng mở rộng trong đề | Trạng thái | Gợi ý cách làm / liên quan |
|---|---|---|---|
| III.1 AI & dự đoán | Dự đoán chi tiêu sắp tới bằng AI/Machine Learning | ❌ | Bản đơn giản: trung bình động 3 tháng theo danh mục. Dùng lại `ReportDao`. |
| III.1 AI & dự đoán | Mẹo tiết kiệm cá nhân hóa theo lịch sử chi tiêu | ❌ | Gần với "nhận xét, gợi ý" ở II.3 và chatbot AI ở II.7, làm sau hai mục đó. |
| III.1 AI & dự đoán | Phát hiện chi tiêu bất thường so với thói quen | ❌ | Dễ nhất phần III: so khoản chi với trung bình của danh mục trong 3 tháng trước, vượt nhiều thì thông báo (cùng kiểu `BudgetNotifier`). |
| III.2 Tự động hóa | Quét hóa đơn/biên lai bằng OCR để nhập nhanh | ✅ | `feat/smart-automation`. Nút "Quét hóa đơn" trong màn thêm giao dịch: chụp ảnh hoặc chọn ảnh có sẵn (không cần quyền máy ảnh/bộ nhớ). ML Kit (qua Google Play services) đọc chữ ngay trên máy; `ReceiptParser` lấy số tiền ở dòng "Tổng thanh toán / Tổng cộng / Total…" (kể cả khi số tiền nằm ở cột khác cùng hàng), bỏ qua tiền khách đưa, tiền thừa, giảm giá; không có nhãn thì lấy số tiền lớn nhất. Dòng đầu (tên cửa hàng) thành ghi chú, rồi `CategorySuggester` gợi ý danh mục. Ảnh chụp bị xóa sau khi đọc. `ReceiptParserTest` qua. |
| III.2 Tự động hóa | Tự phân loại giao dịch theo nội dung | ✅ | **Trùng với II.1**, có luôn nhờ #7 (PR #24). |
| III.2 Tự động hóa | Gợi ý chia thu nhập tháng theo quy tắc 50/30/20 hoặc tự đặt | ✅ | `feat/smart-automation`. Thẻ "Chia thu nhập 50/30/20" ở tab Báo cáo: với thu nhập tháng, ghi mức nên chi/để dành của Thiết yếu, Mong muốn, Tiết kiệm cạnh mức thực tế, nhóm nào vượt hoặc tiết kiệm thiếu thì nhắc. Thiết yếu là ăn uống, đi lại, hóa đơn, giáo dục, sức khỏe, lãi vay; chi khác (cả danh mục tự tạo) là Mong muốn. "Đổi tỷ lệ" để tự đặt (ba số cộng lại 100), "Về 50/30/20" để đặt lại. `IncomePlan`, có test trong `MonthReportTest`. |
| III.3 Tài chính & đầu tư | Liên kết ngân hàng, ví điện tử (Momo, ZaloPay, PayPal) | ❌ | Khó nhất: các ví này không có API công khai cho cá nhân. Bản demo: đọc thông báo/SMS biến động số dư. |
| III.3 Tài chính & đầu tư | Theo dõi tài sản đầu tư (cổ phiếu, crypto, vàng, bất động sản) | ❌ | Bảng mới `investments` (loại, số lượng, giá mua, giá hiện tại nhập tay), tính lãi/lỗ. |
| III.3 Tài chính & đầu tư | Cố vấn tài chính AI: gợi ý chiến lược đầu tư/tiết kiệm | ❌ | Cần chatbot AI (II.7) trước. |

**Thứ tự gợi ý khi đến phần III:** phát hiện bất thường → 50/30/20 → OCR → dự đoán chi tiêu → đầu tư → các mục AI còn lại → liên kết ngân hàng.

**Ước lượng:** 5/8 nhóm chức năng cơ bản có ít nhất một mục 🟡 hoặc ✅ (nhóm 1, 3, 5, 6, 8). Nhóm 6 có dark mode, nhóm 8 có khóa app (`feat/settings`); nhóm 5 mới có offline sẵn nhờ Room. **Nhóm 3 đã xong hết** (ngân sách, cảnh báo, gợi ý điều chỉnh, biểu đồ ngày/tuần/tháng, báo cáo, xuất file, nhận xét) sau khi merge `feat/report-insights`. Các nhóm khác chưa xong hẳn. (Đoạn này viết lúc đầu kỳ, nay đã cũ: phần II đã xong 26/27 mục, chỉ còn đa ngôn ngữ, nên Chức năng ở mức 5–7 điểm nếu ít lỗi.)

---

## 4. Lỗi và rủi ro trong code hiện tại

**Trạng thái sau bước 0:**

| # | Lỗi | Trạng thái | Commit |
|---|---|---|---|
| 1 | `dev` không build được | ✅ Đã sửa | `8fe46f3`, `1ac71cf` |
| 2 | Mất bottom navigation | ✅ Đã sửa | `23d2eef` |
| 3 | Hai lớp dữ liệu cho cùng một bảng | ✅ Đã sửa, xóa `data/local/entity` và `data/local/dao` | `8fe46f3` |
| 4 | Crash khi nhập số tiền | ✅ Đã sửa, ô nhập chỉ nhận số nguyên, có `try/catch` | `586d2b7` |
| 5 | Lưu giao dịch + thẻ không nằm trong một transaction | ✅ Đã sửa, mọi thao tác ghi đi qua `runInBackground` | `8fe46f3` |
| 6 | Đổi schema nhưng không tăng version | ✅ Version 2, `exportSchema = true`, `AutoMigration(1 → 2)`. Máy đã cài bản của PR #11 vẫn phải gỡ app một lần. | `8fe46f3` |
| 7 | Chuỗi tiếng Việt viết thẳng trong Java | ✅ Đã sửa trên `feat/multilanguage`: mọi chữ hiện ra cho người dùng nằm trong `strings.xml` (có `values-en`). Chỉ còn từ khóa tiếng Việt của `VoiceParser`, `ChatBot` và tên gốc khi tạo danh mục mặc định, là dữ liệu chứ không phải chữ hiển thị. | |
| 8 | Code trùng nhau | ✅ Đã xóa `Constants`, `databaseWriteExecutor`, `OperationCallback`, seed trùng. Đọc, đổi và hiển thị tiền chỉ còn ở `MoneyUtils` (đã bỏ `CurrencyFormatter`). Định dạng ngày "dd/MM/yyyy" chỉ còn `DateRanges.DAY` (trước có 4 bản). | `205f299`, `e9b3280` |

Phần dưới giữ nguyên mô tả lúc review để đối chiếu.

**Code này làm gì:** PR #10 dựng lớp dữ liệu Room theo `docs/data-model.md` (UUID, tiền `long`, xóa mềm, ngân sách, có test). PR #11 thêm màn hình danh mục, thẻ và thêm giao dịch. Nhưng PR #11 mang theo **một bộ entity/DAO riêng** cho cùng các bảng, và ghi đè `AppDatabase` cùng `MainActivity` của bản trước.

### Phải sửa

1. **`dev` không build được** (`app/src/main/java/com/example/expensemanager/data/repository/BudgetRepository.java:28, 36, 49, 106`)
   - **Đây là gì:** Repository ngân sách từ PR #10.
   - **Vấn đề:** Nó gọi `db.budgetDao()`, `AppDatabase.getInstance()`, `transactionDao().observeExpense()` và `categoryDao().findById()`. `AppDatabase` mới (từ PR #11) không còn mấy hàm này. Gradle báo 4 lỗi `cannot find symbol`.
   - **Cách sửa:** Làm bước 0 ở mục 5. Đừng sửa riêng file này, vì lỗi gốc là có hai lớp dữ liệu.
   - **Nếu bỏ qua:** Không ai chạy được app từ `dev`. Partner merge #5 vào cũng không chạy.

2. **Mất thanh điều hướng dưới** (`MainActivity.java`, `res/layout/activity_main.xml`)
   - **Đây là gì:** App có 5 tab (Tổng quan, Giao dịch, Ngân sách, Báo cáo, Thêm) do issue đã đóng làm ra.
   - **Vấn đề:** Merge PR #11 thay `MainActivity` bằng một danh sách giao dịch. `Screen.java` và `UiStateView` không còn ai dùng. `NavigationTest` sẽ fail vì không tìm thấy `BottomNavigationView`.
   - **Cách sửa:** Lấy lại `MainActivity` và `activity_main.xml` từ commit `c9a46d0`. Đặt danh sách giao dịch vào tab Giao dịch, mở màn hình Danh mục từ tab Thêm.
   - **Nếu bỏ qua:** Mất phần khung giao diện đã làm (2 điểm Giao diện). Các màn hình sau (Tổng quan, Ngân sách, Báo cáo) không có chỗ để gắn vào.

3. **Hai lớp dữ liệu cho cùng một bảng** (`data/model/*` + `data/local/*Dao.java` so với `data/local/entity/*` + `data/local/dao/*`)
   - **Đây là gì:** Cả `CategoryEntity` và `Category` đều là bảng `categories`. Cả `TransactionEntity` và `Transaction` đều là bảng `transactions`.
   - **Vấn đề:** `AppDatabase` chỉ dùng bộ của PR #11. Bộ này dùng id `long` thay vì UUID, tiền `double`, xóa cứng (`@Delete`), không có `userId`, `currency`, `amountVnd`, `isHidden`, `isDeleted`. Tức là trái với `docs/data-model.md` mà cả nhóm đã chốt ở issue #2. Bộ của PR #10 thì đúng tài liệu và có test, nhưng bị bỏ rơi.
   - **Cách sửa:** Giữ **một** bộ. Nên giữ bộ PR #10, vì nó đúng tài liệu, có test, và các issue #8, ngân sách, nợ đều cần `amountVnd` và UUID. Thêm `Tag` và bảng nối `transaction_tags` (UUID) vào bộ đó. Chuyển UI của PR #11 sang dùng nó. Xóa `data/local/entity/` và `data/local/dao/`.
   - **Nếu bỏ qua:** Mỗi issue sau phải chọn dùng bộ nào. Đến lúc làm đa tiền tệ hay đồng bộ Firebase, id `long` tự tăng sẽ trùng giữa các máy.

4. **App crash khi chỉ gõ dấu chấm ở ô số tiền** (`ui/transaction/AddEditTransactionActivity.java:84`)
   - **Đây là gì:** Nút Lưu đọc số tiền bằng `Double.parseDouble`.
   - **Vấn đề:** Ô nhập có `inputType="numberDecimal"`, nên người dùng gõ được `.` một mình. `Double.parseDouble(".")` ném `NumberFormatException`, không ai bắt, app đóng. Ngoài ra tiền lưu bằng `double`, trái quy tắc ở mục 5.1 của tài liệu.
   - **Cách sửa:** Đọc bằng `new BigDecimal(text)` trong `try/catch`, báo lỗi ngay trên ô nhập, rồi lưu `long` (dùng `MoneyUtils`).
   - **Nếu bỏ qua:** Giáo viên thử nhập sai là app crash ngay lúc demo. Rubric trừ điểm Chức năng khi app "crash không rõ lý do".

### Nên sửa

5. **Lưu giao dịch và thẻ không nằm trong một transaction** (`data/repository/TransactionRepository.java:31-42`, `data/repository/TagRepository.java:52-59`)
   - **Đây là gì:** Thêm giao dịch rồi gắn từng thẻ. Đổi thẻ thì xóa hết thẻ cũ rồi gắn lại.
   - **Vấn đề:** Nếu app bị tắt giữa chừng (sau khi xóa, trước khi gắn lại), giao dịch mất hết thẻ.
   - **Cách sửa:** Dùng `BaseRepository.runInBackground` có sẵn. Nó đã bọc mọi thao tác trong `db.runInTransaction`.
   - **Nếu bỏ qua:** Hiếm gặp, nhưng mất dữ liệu người dùng mà không báo lỗi.

6. **Đổi schema nhưng không tăng version** (`data/local/AppDatabase.java:21-22`)
   - **Đây là gì:** Database vẫn là `version = 1`, nhưng cấu trúc bảng đã khác bản PR #10. `exportSchema = false` nên `schemas/1.json` không còn được cập nhật.
   - **Vấn đề:** Máy nào đã cài bản PR #10 sẽ crash khi mở app: Room báo không kiểm tra được dữ liệu.
   - **Cách sửa:** Trong bước 0, bật lại `exportSchema = true`. Vì app chưa phát hành, gỡ app trên máy test là đủ. Từ đó về sau làm theo `docs/database-migration.md`.
   - **Nếu bỏ qua:** Partner và bạn sẽ gặp crash khi đổi nhánh qua lại và mất thời gian tìm lỗi.

7. **Chuỗi tiếng Việt viết thẳng trong Java** (`MainActivity.java:53`, `CategoryViewModel.java`, `TagViewModel.java`, `CategoryRepository.java`, `AddEditTransactionActivity.java`…)
   - **Đây là gì:** Các thông báo như "Tất cả" và "Đã lưu giao dịch".
   - **Vấn đề:** Đề yêu cầu đa ngôn ngữ (II.6). Chuỗi trong Java không dịch được bằng `values-en/strings.xml`.
   - **Cách sửa:** Chuyển sang `strings.xml` ngay bây giờ, khi còn ít chuỗi.
   - **Nếu bỏ qua:** Để cuối kỳ mới làm thì phải sửa ở rất nhiều file.

### Gọn code (làm luôn trong bước 0)

8. **Code trùng nhau** — xóa được khoảng 200 dòng
   - `util/Constants.TYPE_*` trùng `data/model/TransactionType`: giữ `TransactionType`.
   - `util/CurrencyFormatter.formatVND(double)` trùng vai trò với `MoneyUtils`: giữ một chỗ định dạng tiền, nhận `long`.
   - `AppDatabase.databaseWriteExecutor` (4 luồng) trùng `AppExecutors.io()` (1 luồng, giữ đúng thứ tự ghi): giữ `AppExecutors`.
   - Hai interface `OperationCallback` riêng trong `CategoryRepository` và `TagRepository`, cộng `RepositoryCallback`: giữ `RepositoryCallback`.
   - Seed danh mục trong `AppDatabase.onCreate` trùng `DefaultCategories`: giữ `DefaultCategories` (có id cố định, icon, màu).

**Kết luận review:** ~~sửa 1, 2, 3, 4 trước khi làm chức năng mới~~ ✅ đã sửa 1–6. Còn 7 (chuỗi) và một phần 8.
**Đã kiểm tra thêm:** `RepositoryTest` chạy trên điện thoại thật (Xiaomi): 13/13 qua.
**Chưa kiểm tra:** chưa chạy `NavigationTest`, `MigrationTest`, `PersistenceAndThreadingTest`, `TagSheetRecreationTest` trên máy. Chưa đọc được nội dung issue (repo private). Code của #5 trên máy partner chưa xem.

---

## 5. Đề xuất làm gì tiếp theo

### Bước 0 — Sửa lại `dev` sau merge PR #11 · ✅ đã push lên `dev`

**Tại sao trước tiên:** Không build được thì không làm gì khác được. Partner đang làm #5 trên đúng `Transaction`/`TransactionDao`. Nếu partner viết tiếp trên bộ `Transaction(double, long id)` thì sau này phải viết lại.

**Việc cần làm:**
1. [ ] **Báo partner**: bộ dữ liệu PR #10 đã được giữ, bộ `Transaction` cũ đã xóa. #5 phải chuyển sang `TransactionEntity`.
2. [x] Một lớp dữ liệu duy nhất theo `docs/data-model.md`, thêm `TagEntity` và `transaction_tags`.
3. [x] Lấy lại bottom navigation. Danh sách giao dịch vào tab Giao dịch, Danh mục mở từ tab Thêm.
4. [x] Chuyển màn hình danh mục và thẻ (#4, #6) sang lớp dữ liệu mới, xóa mềm theo mục 4.2 của tài liệu.
5. [x] Sửa lỗi số 4 (nhập số tiền).
6. [ ] **Xong khi:** `./gradlew assembleDebug` và `./gradlew connectedAndroidTest` đều qua, app mở lên có 5 tab. *(Build qua, `RepositoryTest` qua trên máy thật. Các test giao diện chưa chạy.)*
7. [x] Push `dev`.
8. [ ] Đóng #2 trên GitHub. #4, #6 đóng sau khi có ảnh minh chứng (mục 2). *(Chưa xác nhận được trạng thái vì repo private.)*

### Bước 1 — Issue #12: **Ngân sách theo danh mục** · ✅ đã merge vào `dev` (PR #13)

**Đã làm** (4 commit, merge qua PR #13):

| Commit | Nội dung |
|---|---|
| `e9b3280` | `MoneyUtils.parseVnd`: đọc số tiền người dùng nhập, dùng chung cho form giao dịch và form ngân sách. Có unit test. |
| `60f177e` | `BudgetProgress` và query `observeProgress`/`getProgress`: lấy ngân sách kèm số đã chi trong một query. `findCrossedBy`: tìm ngân sách vừa bị vượt 80%/100%. Có unit test và test trên máy. |
| `3140bc0` | Tab Ngân sách (`ui/budget/`): chọn tháng, thanh tiến độ đổi màu, số còn lại, thêm/sửa/xóa. Form là `DialogFragment` nên giữ dữ liệu khi xoay màn hình. Xin quyền thông báo (Android 13+). |
| `5c62a35` | `BudgetNotifier`: gửi thông báo khi lưu khoản chi làm ngân sách vượt ngưỡng; bấm vào mở tab Ngân sách. |

**Còn lại:**
1. [ ] Test tay theo mục "Xong khi" của issue: màu 80%/100%, thông báo, xoay màn hình.
2. [x] PR `feat/budget` → `dev` (PR #13) đã merge.
3. [ ] Tự đóng #12 (merge vào `dev` không tự đóng issue).
4. [ ] Báo partner: khi #5 có phần sửa giao dịch thì gọi `BudgetNotifier.checkAfterSave(context, transaction)` sau khi lưu.

**Chưa làm (ngoài phạm vi #12):** ngân sách nhóm, ngân sách tự lặp sang tháng sau, thông báo khi hạ hạn mức xuống dưới số đã chi.

**Lý do chọn issue này (giữ lại để đối chiếu):**
- **Không đụng file của partner.** #5 làm màn hình giao dịch, ngân sách là tab riêng (`Screen.BUDGET` đã có).
- **Nửa việc đã xong.** `BudgetRepository`, `BudgetDao`, kiểm tra trùng và test đều có từ PR #10. (`observeSpent` sau đó được thay bằng `observeProgress`.)
- **Có trong mục tiêu chính của đề** (I và II.3) và mở đường cho #9 Tổng quan.

**Phạm vi:**
- Tab Ngân sách: chọn tháng, danh sách ngân sách, mỗi dòng có thanh tiến độ đã chi/hạn mức và số còn lại.
- Thêm/sửa/xóa ngân sách (tổng tháng hoặc theo danh mục chi).
- Cảnh báo khi đạt 80% và 100%: tô màu trên màn hình + thông báo Android khi lưu giao dịch làm vượt mức.

### Bước 2 — Issue #9: **Tổng quan** · ✅ đã merge vào `dev` (PR #14)

**Đã làm** (2 commit trên `feat/dashboard`):

| Commit | Nội dung |
|---|---|
| `9a06937` | `BudgetAdapter` ẩn nút sửa/xóa khi không truyền hành động, để dùng lại danh sách ngân sách ở chế độ chỉ xem. |
| `f15c773` | Tab Tổng quan (`ui/dashboard/`): số dư tháng (đỏ khi âm), tổng thu và tổng chi; "Ngân sách cần chú ý" (ngân sách ≥ 80%, tự ẩn khi không có); 5 giao dịch gần nhất; hai nút "Xem tất cả" mở tab Ngân sách và tab Giao dịch; nút + thêm giao dịch; trạng thái trống. Không thêm query mới, không đụng `TransactionDao`/`TransactionRepository`. `NavigationTest` chuyển phần kiểm tra trạng thái trống sang tab Báo cáo. |

**Kiểm tra:** build, unit test, lint qua; `RepositoryTest` 13/13 trên máy thật; ảnh chụp tab Tổng quan trên điện thoại hiện đúng số dư, thu/chi, giao dịch gần nhất ở chế độ tối.

**Còn lại:**
1. [ ] Kiểm tra tay phần ảnh chụp chưa thể hiện: mục ngân sách cần chú ý (cam/đỏ), hai nút "Xem tất cả", chỉ hiện 5 giao dịch, xoay màn hình.
2. [x] Push `feat/dashboard`, mở PR vào `dev`, merge (PR #14). Còn tự đóng #9 nếu PR chưa đóng nó.
3. [ ] Chạy `NavigationTest` trên máy ảo: trên Xiaomi bị MIUI chặn bấm tự động (`INJECT_EVENTS`), chưa bật được "Gỡ lỗi USB (Cài đặt bảo mật)".

**Chưa làm (ngoài phạm vi):** chọn tháng ở Tổng quan (luôn là tháng hiện tại), biểu đồ nhỏ.
**Nợ kỹ thuật:** "Giao dịch gần nhất" tải mọi giao dịch rồi lấy 5 (có comment `shortcut:` trong `DashboardViewModel`); thêm query `LIMIT` khi dữ liệu nhiều.

### Bước 3 — **Báo cáo & biểu đồ** (issue mới) · ✅ đã merge vào `dev` (PR #15)

**Đã làm:**

| Commit dự kiến | Nội dung |
|---|---|
| `build: thêm MPAndroidChart` | Thêm JitPack vào `settings.gradle.kts`, chỉ cho phép group `com.github.PhilJay`. Thêm MPAndroidChart v3.1.0 vào version catalog và `app/build.gradle.kts`. |
| `feat(report): truy vấn và MonthReport` | `ReportDao` lấy giao dịch của 6 tháng bằng một query (không đổi schema). `MonthReport` gom tổng thu/chi, chi theo ngày (giờ Việt Nam), chi theo danh mục, so sánh 6 tháng, và tạo CSV (escape dấu phẩy/nháy, thêm `'` trước ghi chú bắt đầu bằng `= + - @` để chặn công thức Excel). Kèm `MonthReportTest`. |
| `feat(report): tab Báo cáo và xuất file` | `ui/report/`: chọn tháng ‹ ›; tổng thu/chi/số dư; biểu đồ tròn theo danh mục (màu của danh mục); cột theo ngày; cột nhóm thu/chi 6 tháng; trạng thái trống; màu chữ theo chế độ sáng/tối. `ReportExporter` ghi CSV/PDF vào `cache/reports` và chia sẻ qua `FileProvider`. `MainActivity` thêm 6 dòng. `NavigationTest` chuyển phần kiểm tra placeholder sang màn hình Khoản vay. |

**Kiểm tra:** build, unit test, lint qua; `MonthReportTest` 3/3. Trên điện thoại: ảnh chụp tab Báo cáo ở chế độ tối; đã kiểm tra tay biểu đồ 6 tháng, đổi tháng, tháng trống, xuất CSV (mở bằng Excel/Sheets đúng tiếng Việt), xuất PDF, xoay màn hình.

**Còn lại:**
1. [ ] Tạo issue "Báo cáo & biểu đồ" trên GitHub nếu chưa có.
2. [x] Commit 3 commit trên, push `feat/report`, merge vào `dev` (PR #15).
3. [ ] Chạy `NavigationTest` trên máy ảo (MIUI chặn bấm tự động).

**Chưa làm (ngoài phạm vi):** xuất toàn bộ dữ liệu một lần, gửi email tự động (đang dùng bảng chia sẻ của Android).
**Lưu ý:** tổng trong PDF có tính cả giao dịch đã ẩn, còn danh sách thì không liệt kê chúng (PDF có ghi chú). Nếu muốn giấu hẳn thì đổi tổng trong file xuất sang chỉ tính giao dịch không ẩn.

### Bước 4 — Làm nốt nhóm 3 · ✅ đã merge vào `dev` (PR #16)

**Đã làm:**

| Commit | Nội dung |
|---|---|
| `feat(budget): gợi ý mức chi tối đa mỗi ngày` | `BudgetProgress.dailyAllowance(today)`: số còn lại ÷ số ngày còn lại của tháng (tính cả hôm nay), 0 khi đã hết hạn mức, −1 khi không phải tháng hiện tại. Thẻ ngân sách hiện dòng gợi ý; thông báo cảnh báo thêm dòng này khi kéo ra. Kèm test trong `BudgetProgressTest`. |
| `feat(report): biểu đồ theo tuần và nhận xét` | `MonthReport` thêm chi theo tuần (khối 7 ngày), danh mục tăng chi nhiều nhất so với tháng trước, % thay đổi chi, tỷ lệ để dành. `ReportInsights` viết thành câu nhận xét (dùng chung cho màn hình và PDF). Nút Theo ngày / Theo tuần, giữ lựa chọn khi xoay màn hình. PDF có mục "Nhận xét", câu dài tự xuống dòng. Kèm test trong `MonthReportTest`. |

**Kiểm tra:** build, unit test, lint qua. Trên điện thoại: ảnh chụp thẻ Nhận xét và dòng gợi ý trên ngân sách đúng số (1.000.000 ÷ 29 ngày = 34.482 ₫); đã kiểm tra tay nút Theo tuần, xoay màn hình, PDF có mục Nhận xét, thông báo có dòng gợi ý.

**Còn lại:**
1. [x] Push `feat/report-insights`, mở PR vào `dev`, merge (PR #16).
2. [ ] Hỏi giảng viên: "theo tuần" tính theo khối 7 ngày trong tháng có được không, hay phải theo tuần lịch thứ Hai–Chủ nhật.

### Bước 5 — **Cài đặt & bảo mật** (issue mới) · ✅ đã merge vào `dev` (PR #19)

**Đã làm:**

| Commit | Nội dung |
|---|---|
| `build: thêm androidx.biometric và lifecycle-process` | `biometric` 1.4.0 cho lời nhắc vân tay/khuôn mặt/mã khóa máy; `lifecycle-process` để biết khi cả app ra nền. |
| `feat(settings): màn hình Cài đặt` | `ui/settings/`: `AppSettings` lưu cài đặt bằng SharedPreferences (cài đặt theo từng máy, không đổi database); `SettingsScreen` thay placeholder Cài đặt; `AppLock` hỏi xác thực khi mở app và khi quay lại từ nền cho **mọi** màn hình (không phải sửa từng Activity). `ExpenseApp` (lớp `Application`, khai báo trong manifest) áp dụng chế độ màu và khóa trước khi mở màn hình. `MainActivity` thêm 4 dòng. |

**Cách khóa hoạt động:** xác thực bằng vân tay hoặc khuôn mặt, có mã PIN/hình vẽ của máy làm dự phòng. Bấm Back ở lời nhắc thì đóng app. Máy chưa có khóa màn hình thì không cho bật. Nếu sau này người dùng gỡ khóa màn hình của máy thì app tự mở, để không khóa luôn người dùng ở ngoài.

**Kiểm tra:** build, unit test, lint qua. Trên điện thoại: ảnh chụp màn hình Cài đặt ở chế độ tối và sáng; lời nhắc hiện khi mở lại từ nền; đã kiểm tra tay xác thực, bấm Back, đổi Sáng/Tối/Theo máy, bật/tắt khóa, khóa khi quay lại từ màn hình Danh mục, xoay màn hình khi lời nhắc đang hiện.

**Còn lại:**
1. [x] Push `feat/settings`, PR vào `dev`, merge (PR #19). Còn tạo issue "Cài đặt & bảo mật".
2. [x] Sao lưu và khôi phục (nhóm 8): xem bước 6.
3. [ ] Chọn màu chủ đạo (nhóm 6), nếu còn thời gian.

**Chưa làm:** test tự động cho khóa app (phụ thuộc phần cứng vân tay). Ảnh thu nhỏ trong danh sách app gần đây vẫn thấy nội dung, chưa dùng `FLAG_SECURE` để còn chụp màn hình được khi demo.

### Bước 6 — **Sao lưu & khôi phục** và **Nợ & khoản vay** · ✅ đã merge vào `dev` (PR #20)

**Đã làm** (nên tách 3 commit):

| Commit | Nội dung |
|---|---|
| `feat(settings): sao lưu và khôi phục dữ liệu` | `DatabaseBackup`: sao lưu bằng `VACUUM INTO` (một file gọn, gồm cả phần còn trong file WAL, không phải đóng database) vào `cache/backups`, chia sẻ qua `FileProvider`. Khôi phục: chép file đã chọn vào cache, kiểm tra là SQLite có bảng của app và `user_version` từ 1 đến version hiện tại, đóng database, **đổi tên nguyên khối** đè file cũ (lỗi giữa chừng thì vẫn còn file cũ), xóa WAL cũ, khởi động lại app. Cài đặt (SharedPreferences) không nằm trong bản sao lưu vì thuộc từng máy. |
| `feat(debt): bảng nợ và lần trả, database version 3` | `DebtEntity`, `DebtPaymentEntity`, `DebtProgress` (còn lại, đã xong, quá hạn, lãi gợi ý đều tính ra, không lưu), `DebtDao`, `DebtRepository` (kiểm tra đầu vào; trả nợ và giao dịch tiền lãi được lưu trong **một transaction**). `AppDatabase` version 3, `AutoMigration(2→3)`, `app/schemas/.../3.json`. |
| `feat(debt): màn hình Khoản vay và nhắc hạn trả` | `ui/debt/`: `DebtScreen` thay placeholder (tổng còn phải trả/còn phải thu, thẻ có thanh tiến độ, bấm vào để Trả nợ/Thu nợ, Lịch sử trả, Sửa, Xóa; xóa khoản vay thì xóa luôn các lần trả và giao dịch lãi, đúng mục 4.2 tài liệu); `DebtEditDialog`, `DebtPaymentDialog` (giữ dữ liệu khi xoay màn hình); `DebtReminder` hẹn alarm 8h sáng mỗi ngày (cửa sổ 1 tiếng, không cần quyền báo thức chính xác). `MainActivity` thêm 4 dòng, `ExpenseApp` thêm 1 dòng. `NavigationTest` chuyển phần kiểm tra placeholder sang màn hình Nhắc thanh toán. |

**Kiểm tra:** build, unit test (`DebtProgressTest` dùng đúng ví dụ 24.658 ₫ trong tài liệu), lint qua. Trên điện thoại: `DebtRepositoryTest` 4/4, `DebtReminderTest`, `DatabaseBackupTest` 2/2, `MigrationTest` qua; màn hình Khoản vay mở được; `dumpsys alarm` thấy alarm 8:00 hôm sau. 5 test Espresso vẫn không chạy được vì MIUI chặn bấm tự động (lỗi cũ, không do thay đổi này).

**Còn lại:**
1. [x] Test tay: thêm/sửa/xóa khoản vay, trả nợ có lãi (kiểm tra giao dịch "Lãi vay" xuất hiện ở tab Giao dịch và Báo cáo), lịch sử trả, sao lưu gửi qua Drive/Zalo, khôi phục từ file đó.
2. [x] Commit, push, PR vào `dev` (PR #20). [ ] Tạo issue "Nợ & khoản vay".
3. [ ] Báo partner về database version 3 (xem mục 0).

**Chưa làm:** sau khi máy khởi động lại, nhắc hạn trả chỉ chạy lại khi mở app (có comment `shortcut:` trong `DailyReminder`). Ngày trả nợ luôn là hôm nay, chưa chọn được ngày khác. Chưa sửa/xóa một lần trả đã ghi. Tiền lãi tự ghi chưa kích hoạt cảnh báo ngân sách.

### Bước 7 — **Nhắc thanh toán định kỳ** (#18), **màu chủ đạo**, **xuất toàn bộ** · ✅ đã merge vào `dev` (PR #20)

**Đã làm** (2 commit: phần dữ liệu riêng, còn 3 phần giao diện dùng chung `strings.xml`, `ExpenseApp`, `SettingsScreen` nên đi chung một commit):

| Phần | Nội dung |
|---|---|
| Dữ liệu nhắc thanh toán, database version 4 | `ReminderEntity` (kèm `nextDueDate()` theo mục 6.3 tài liệu), `ReminderWithCategory`, `ReminderDao`, `ReminderRepository` (kiểm tra đầu vào; "Đã thanh toán" lưu khoản chi và chuyển kỳ trong **một transaction**). `AppDatabase` version 4, `AutoMigration(3→4)`, `4.json`. `CategoryRepository.delete` chuyển lời nhắc sang "Khác" (mục 4.2). |
| Màn hình Nhắc thanh toán và thông báo hằng ngày | `ui/reminder/`: `ReminderScreen` thay placeholder; `ReminderEditDialog`, `ReminderPaidDialog`. `DebtReminder` đổi thành `DailyReminder`: một alarm 8h sáng kiểm tra cả khoản vay lẫn lời nhắc, hai thông báo riêng (hai kênh). Không thêm WorkManager. `NavigationTest` chuyển phần kiểm tra placeholder sang màn hình Nhóm. |
| Chọn màu chủ đạo | 4 theme overlay (`themes.xml`, `accent_colors.xml` sáng và tối), `AppSettings.applyAccent` chạy trong `ExpenseApp` trước khi mỗi Activity tạo giao diện. Thanh ngân sách đọc màu từ theme thay vì `R.color.primary`. |
| Xuất toàn bộ giao dịch ra CSV | `ReportExporter.shareAll` dùng chung phần ghi file và chia sẻ với xuất theo tháng; `MonthReport.toCsv` nhận danh sách bất kỳ; nút trong Cài đặt → Dữ liệu. |

**Kiểm tra:** build, lint, unit test (`ReminderEntityTest`, CSV nhiều tháng) qua. Trên điện thoại: 26 test qua; dữ liệu thật lên v4; ảnh chụp màn hình Nhắc thanh toán và Cài đặt với màu Tím; `dumpsys alarm` thấy `DailyReminder`.

**Còn lại:**
1. [x] Test tay: thêm lời nhắc, bấm "Đã thanh toán" (xem khoản chi ở tab Giao dịch, lời nhắc nhảy sang tháng sau), đổi từng màu chủ đạo ở cả chế độ sáng và tối, xuất toàn bộ rồi mở bằng Excel.
2. [x] Commit, push, PR vào `dev` (PR #20). Đóng #18 nếu PR chưa tự đóng.
3. [ ] Báo partner: database version 4, `DailyReminder` thay `DebtReminder`.

**Chưa làm:** nhắc qua email/SMS. Kiểu `DEBT` của `reminders` không có trên form, vì khoản vay đã tự nhắc theo hạn trả. Ngày thanh toán luôn là hôm nay.

### Bước 8 — **Đăng nhập Firebase** (email + mật khẩu, số điện thoại + OTP) · ✅ đã merge vào `dev` (PR #21, #22)

Chia 2 PR: PR này **chỉ đăng nhập**; đồng bộ dữ liệu lên Firestore là PR sau. Không đăng nhập thì app vẫn chạy offline như cũ.

| Phần | Nội dung |
|---|---|
| Thêm Firebase vào build | `libs.versions.toml`: Firebase BoM 35.2.0, `firebase-auth`, plugin `google-services` 4.6.0. `app/google-services.json` (project `expense-manager-2b37d`). |
| Màn hình đăng nhập | `ui/account/LoginActivity` + `activity_login.xml`. Tab Email: Đăng nhập, Tạo tài khoản mới, Quên mật khẩu. Tab Số điện thoại: Gửi mã OTP, nhập mã, Xác nhận, Gửi lại mã. Lỗi Firebase đổi thành câu tiếng Việt (sai mật khẩu, email đã có tài khoản, mật khẩu yếu, mã OTP sai/hết hạn, thử quá nhiều lần, mất mạng). Đăng nhập xong tự đóng màn hình. |
| Mục Tài khoản trong Cài đặt | Hiện "Chưa đăng nhập" hoặc email/số điện thoại đang đăng nhập; nút Đăng nhập / Đăng xuất. Đăng xuất không xóa dữ liệu trên máy. |

**Kiểm tra:** build, lint, unit test (`LoginActivityTest`: chuẩn hóa số điện thoại) qua. Trên điện thoại: mục Tài khoản hiện đúng khi chưa đăng nhập. Phần bấm đăng nhập phải test tay vì MIUI chặn thao tác giả lập. Đã test tay: đăng nhập OTP bằng số test, tạo tài khoản email. Lỗi do chưa bật cách đăng nhập trong console giờ báo "Cách đăng nhập này chưa được bật cho ứng dụng".

**Còn lại:**
1. [x] Firebase console: bật Email/Password và Phone; thêm SHA-1 và SHA-256 của khóa debug vào app Android; thêm số điện thoại test; **Authentication → Settings → SMS region policy: cho phép Vietnam** (thiếu bước này thì gửi mã báo "Không đăng nhập được", log ghi `SMS unable to be sent until this region enabled`). Gói Spark gửi được 10 SMS thật/ngày, số test không tính.
2. [ ] Test tay: ~~đăng nhập bằng số test~~ ✅, ~~tạo tài khoản email~~ ✅; còn đăng xuất rồi đăng nhập lại, sai mật khẩu, quên mật khẩu, thử 1 lần với số thật.
3. [x] Commit (gồm cả `app/google-services.json`), push, PR vào `dev` (PR #21, #22). [ ] Báo partner: build có thêm Firebase, cần sync Gradle.

**Chưa làm:** Xoay màn hình đúng lúc đang gửi SMS thì phải bấm gửi lại (có comment `shortcut:`). Chưa xác minh email sau khi tạo tài khoản. Bản release cần thêm SHA của khóa ký release vào Firebase.

### Bước 9 — **Đồng bộ dữ liệu lên Firestore** · ✅ đã merge (PR #23, #25)

Cách làm ghi ở `docs/data-model.md`, mục 3.1. Không đổi database (đã có UUID, `updatedAt`, `isDeleted` từ bước 0).

| Phần | Nội dung |
|---|---|
| Thư viện | `firebase-firestore` (cùng BoM 35.2.0). Gói Spark miễn phí: 50.000 lượt đọc, 20.000 lượt ghi mỗi ngày. |
| `data/sync/SyncStore` | Phần database: đọc các dòng đổi sau một mốc thành `Map`, ghi dòng từ mây nếu `updatedAt` mới hơn (dùng UPDATE, không dùng INSERT OR REPLACE vì REPLACE xóa dòng cũ và kéo theo xóa thẻ). Danh sách thẻ đi kèm giao dịch (`tagIds`). |
| `data/sync/CloudSync` | Phần mạng: kéo về theo `syncedAt` của server (không phụ thuộc giờ trên điện thoại), mốc riêng cho từng bảng; đẩy lên theo lô 500; chờ tối đa 60 giây để không treo khi mất mạng. Chạy trên luồng riêng, không chặn luồng database. |
| Giao diện | Cài đặt → Tài khoản: "Đồng bộ lần cuối: …" và nút **Đồng bộ ngay**. Tự đồng bộ khi mở app và ngay sau khi đăng nhập. |
| Sửa nhỏ | `TagRepository.detach` cập nhật `updatedAt` của giao dịch (`TagDao.touchTransaction`), để việc gỡ thẻ cũng được đồng bộ. |

**Kiểm tra:** build, lint, unit test qua; Trên điện thoại: `SyncStoreTest` (4 test: hai database trong bộ nhớ đóng vai hai máy) và `RepositoryTest` (13 test) đều qua. Đồng bộ thật với tài khoản email: lần đầu đẩy 2 thẻ, 3 giao dịch, 5 ngân sách, 1 lời nhắc lên Firestore; lần hai kéo về đúng các bảng đó (mốc `syncedAt` của server tăng), Cài đặt hiện "Đồng bộ lần cuối".

**Còn lại:**
1. [x] Firebase console → **Firestore Database → Create database** (chọn vùng `asia-southeast1`, chế độ production), rồi tab **Rules** dán rule chỉ cho mỗi người đọc/ghi dữ liệu của mình (xem dưới), **Publish**.
2. [x] Chạy `SyncStoreTest` trên điện thoại bằng `am instrument` (không dùng `connectedAndroidTest`).
3. [ ] Test tay (đã xong đẩy lên và kéo về trên một máy; kéo về được thử bằng cách sửa document trong console rồi xóa mốc `pull_<uid>_transactions_*` trong `shared_prefs/sync.xml`, vì sửa tay trong console **không** đổi `syncedAt` nên app không thấy; máy thật đẩy lên thì luôn có `syncedAt` mới). Còn thử với máy thứ hai: máy A đăng nhập, thêm giao dịch có thẻ, bấm Đồng bộ ngay; máy B (hoặc máy ảo) đăng nhập cùng tài khoản → thấy giao dịch đó; sửa/xóa ở B, đồng bộ, rồi đồng bộ ở A → A đổi theo. Xem dữ liệu trong Firestore console.
4. [x] Commit, push, PR vào `dev` (PR #23, #25).

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

**Chưa làm / giới hạn:** dữ liệu trên máy luôn thuộc người đang đăng nhập: đăng xuất rồi đăng nhập tài khoản khác thì dữ liệu trên máy được đẩy lên cả tài khoản đó. Khôi phục từ file sao lưu không xóa bản trên mây, dòng nào trên mây mới hơn sẽ kéo về đè lại. Một dòng mây thiếu danh mục cha thì bị bỏ qua (có comment `shortcut:`). Hai máy lệch giờ nhiều thì "bản sửa sau thắng" so theo giờ của từng máy. App chưa chặn `updatedAt` ở tương lai: một dòng có `updatedAt` quá lớn sẽ thắng mọi lần sửa sau. Đã gặp khi sửa tay trong console (gõ thừa chữ số, ra năm 2343) và phải sửa lại trong database trên máy. **Không sửa `updatedAt` bằng tay trong console.**

### Bước 10 — **Ngân sách chung với gia đình, bạn bè** · ✅ đã merge (PR #26)

Thiết kế ở `docs/data-model.md`, đoạn "Ngân sách chung" (mục 3.1). Không đổi database Room: ngân sách chung chỉ nằm trên Firestore.

| Phần | Nội dung |
|---|---|
| `data/shared/SharedBudgetRepository` | Tạo, tham gia bằng mã (mã = id document), rời, sửa tên/hạn mức, xóa (kèm mọi khoản chi), thêm/xóa khoản chi. Thêm/xóa khoản chi cập nhật luôn tổng tháng (`spent.<yyyy-MM>`) trong cùng batch. Danh sách nghe thay đổi trực tiếp (snapshot listener), theo đăng nhập/đăng xuất. |
| `ui/budget/SharedBudgetScreen` | Thêm → **Ngân sách chung**. Dùng lại thẻ ngân sách cá nhân (`BudgetAdapter`): thanh tiến độ, màu 80%/100%, "nên chi tối đa X ₫/ngày". ✎: thêm khoản chi, các khoản chi tháng này (chạm khoản của mình để xóa), thành viên, mời bằng mã (bảng chia sẻ), sửa (người tạo). Thùng rác: người tạo xóa, thành viên rời. Khi app mở và tổng chi vượt 80%/100% (kể cả do người khác) thì có thông báo. Chưa đăng nhập thì có nút Đăng nhập. |
| `firestore.rules` | Rule cho cả đồng bộ và ngân sách chung. Chỉ thành viên đọc; ai có mã chỉ tự thêm mình; người tạo không chuyển quyền, không rời; khoản chi chỉ người chi hoặc người tạo xóa; hạn mức và số tiền phải là số nguyên > 0. |

**Kiểm tra:** build, lint, unit test (39, có `SharedBudgetTest`) qua. Trên điện thoại: `SharedBudgetRepositoryTest` chạy với Firestore thật bằng tài khoản đang đăng nhập (tạo → thêm khoản chi → tổng tháng tăng → liệt kê → rule chặn đổi chủ, chặn người tạo rời, mã sai không tham gia được → xóa khoản chi → xóa ngân sách → mã cũ hết dùng được), qua 2 lần liên tiếp. Màn hình mở được, hiện trạng thái trống đúng.

**Còn lại:**
1. [x] Publish `firestore.rules` trong Firebase console.
2. [ ] Test tay trên giao diện (MIUI chặn bấm tự động): tạo ngân sách, thêm khoản chi, mời bằng mã.
3. [ ] Tài khoản thứ hai (partner hoặc máy ảo) nhập mã → thấy cùng ngân sách; một người thêm khoản chi, người kia thấy số đã chi tăng ngay; rời; người tạo xóa.
4. [x] Commit, push, PR vào `dev` (PR #26).

**Chưa làm / giới hạn:** khoản chi chung không tự thành giao dịch cá nhân (muốn tính vào chi tiêu riêng thì nhập thêm ở tab Giao dịch). Chỉ tính bằng VND. Thông báo cho người khác chỉ đến khi app của họ đang mở (đẩy thông báo khi app tắt cần Cloud Functions, gói trả phí). Thành viên có thể tự ghi `spent` sai qua API vì rule chỉ kiểm tra người ghi là thành viên (tin nhau trong gia đình, bạn bè). Hộp thoại nhập đóng khi xoay màn hình. Xóa ngân sách quá 500 khoản chi một lần sẽ lỗi (comment `shortcut:`).

### Bước 11 — **Trợ lý chi tiêu (chatbot)** · ✅ đã merge (PR #27)

Không đổi database, không cần mạng: đọc dữ liệu đã có bằng các truy vấn của tab Báo cáo, Ngân sách, Khoản vay.

| Phần | Nội dung |
|---|---|
| `ui/chat/ChatBot` | Java thuần, có unit test. Bỏ dấu câu hỏi (dùng chung `CategorySuggester.normalize` của #7), khớp nguyên từ theo từ khóa, chọn ý định: chào/hướng dẫn, khoản vay, ngân sách, lời khuyên, so sánh, danh mục tốn nhất, số dư/tiết kiệm, thu nhập, chi tiêu (cả theo một danh mục). Hiểu "tháng này", "tháng trước", "tháng 10", "tháng 3/2025". Không hiểu thì trả lời danh sách câu hỏi mẫu. |
| `ui/chat/ChatViewModel` | Giữ cuộc trò chuyện khi xoay màn hình, đổi tab. Mỗi câu hỏi đọc dữ liệu tháng được hỏi trên luồng nền: giao dịch 6 tháng (`MonthReport`), tiến độ ngân sách, khoản vay, nhận xét (`ReportInsights`). |
| `ui/chat/ChatScreen` | Thêm → **Trợ lý chi tiêu**: bong bóng chat, ô nhập (Enter để gửi), hàng gợi ý câu hỏi bấm được. |

**Kiểm tra:** build, lint, unit test (43, có `ChatBotTest`: tháng trong câu hỏi, chi/thu/số dư, một danh mục, top danh mục, so sánh, ngân sách, khoản vay, câu không hiểu) qua. Test bắt được một lỗi: "tiết kiệm được" và "kiếm được" bỏ dấu giống nhau nên bị hiểu là hỏi thu nhập, đã sửa thứ tự. Trên điện thoại: `ChatViewModelTest` (hỏi mọi câu gợi ý trên database thật, chỉ đọc) qua 2/2; màn hình mở được, hiện lời chào, câu hỏi mẫu và hàng gợi ý.

**Còn lại:**
1. [x] Chạy `ChatViewModelTest` bằng `am instrument`.
2. [ ] Hỏi thử vài câu trên giao diện (MIUI chặn bấm tự động).
3. [x] Commit, push, PR vào `dev`.

**Chưa làm / giới hạn:** không phải AI thật: câu hỏi ngoài các mẫu trên thì trả lời "chưa hiểu" kèm gợi ý. Chỉ tiếng Việt, câu trả lời viết trong code (khi làm #17 đa ngôn ngữ phải chuyển vào `strings.xml`). Số tiền luôn hiện bằng VND, không theo tiền tệ hiển thị. Chỉ nhận ra danh mục đã có chi trong tháng hoặc có ngân sách. Muốn trả lời tự nhiên hơn thì gọi API AI qua server trung gian (Cloud Functions, gói trả phí), không đặt API key trong app.

### Bước 12 — **Nhóm/chia tiền** · ✅ code xong trên `feat/group-split`, chưa commit

Không có bảng Room: nhóm nằm trên Firestore như ngân sách chung (xem `docs/data-model.md`, "Nhóm chia tiền"; thiết kế quỹ chung bằng Room ở mục 3.10 bỏ).

| Phần | Nội dung |
|---|---|
| `data/shared/GroupMath` | Java thuần, có unit test. Chia đều (tiền lẻ từng đồng cho người đầu danh sách, tổng luôn đúng), thay đổi số dư của một khoản chi, gợi ý ai trả ai (người nợ nhiều nhất trả người được nhận nhiều nhất). |
| `data/shared/GroupRepository`, `Group`, `GroupExpense` | `groups/{mã mời}` với `balances`, khoản chi trong `expenses`. Thêm/xóa khoản chi và "đã trả" cập nhật số dư trong cùng một batch. |
| `data/shared/Membership`, `Mine` | Tham gia bằng mã, rời, danh sách "của tôi" theo đăng nhập: tách ra từ `SharedBudgetRepository` để ngân sách chung và nhóm dùng chung. |
| `ui/group/GroupScreen` | Thêm → **Nhóm** (thay màn hình chờ): thẻ nhóm hiện số thành viên và "Bạn được nhận lại / cần trả / đã cân bằng". Bấm vào nhóm: thêm khoản chi (ai trả, chia cho ai), ai trả ai, các khoản chi (xóa khoản mình ghi), thành viên và số dư, mời bằng mã, đổi tên/xóa (người tạo), rời (chỉ khi số dư 0). |
| `ui/common/FormDialog` | Hộp thoại nhập tên/số tiền/ghi chú tách ra từ `SharedBudgetScreen` để hai màn hình dùng chung. |
| `firestore.rules` | Khối `groups`: thành viên đọc; người trả và người chia phải là thành viên; người tạo đổi tên, xóa; rời được khi số dư 0. |

**Kiểm tra:** build, lint, unit test (47, có `GroupMathTest`) qua. Trên điện thoại: `GroupRepositoryTest` (Firestore thật, có kiểm tra rule) qua 1/1, `SharedBudgetRepositoryTest` chạy lại sau khi tách `Membership` vẫn qua; màn hình Nhóm tải được, hiện "Chưa có nhóm". `NavigationTest` sửa phần trạng thái chung (không còn màn hình chờ nào). Đã chạy trên điện thoại (bật "Gỡ lỗi USB (Cài đặt bảo mật)" để MIUI cho bấm tự động; chạy khi đang ở màn hình chính, không để Tùy chọn nhà phát triển mở phía dưới): `moreChildren…` (có màn hình Nhóm) và `sharedStates…` qua; Sửa hai lỗi của chính test (không đổi code app): (1) MIUI có lúc từ chối chụp màn hình hệ thống hơn 10 giây, nên `screenshot()` giờ vẽ thẳng cửa sổ app ra ảnh (`decor.draw`) thay cho `UiAutomation.takeScreenshot`; (2) cú bấm ← ngay sau khi xoay bị bỏ qua vì màn hình chưa xoay xong, nên `rotate()` chờ hệ thống yên (`UiAutomation.waitForIdle`). Sau khi sửa, cả bộ 4 test **qua 4/4 lượt** liên tiếp; ảnh minh chứng trong `files/p03` đúng nội dung. Lưu ý khi chạy: về màn hình chính trước (không để Tùy chọn nhà phát triển mở phía dưới); test xoay làm MIUI đặt khóa xoay về ngang, chạy xong trả lại bằng `adb shell settings put system user_rotation 0`. Thấy thêm: màn hình Ngân sách khi xoay ngang, nút + che mất chữ "Còn lại …" trên thẻ.

**Còn lại:**
1. [x] Publish lại `firestore.rules` trên Firebase console.
2. [x] Chạy `GroupRepositoryTest` bằng `am instrument` (Firestore thật: tạo nhóm, khoản chi, rule chặn người ngoài, xóa).
3. [x] Bấm thử trên điện thoại với một tài khoản (adb tự bấm): tạo nhóm (bỏ trống tên thì báo lỗi), bảng mời bằng mã tự mở, thẻ "1 thành viên · Đã cân bằng"; thêm khoản chi (bỏ trống số tiền thì báo lỗi, không bỏ tích được người chia cuối cùng); ai trả ai ("Mọi người đã cân bằng"), các khoản chi, thành viên và số dư; đổi tên; xóa khoản chi; xóa nhóm (về "Chưa có nhóm"). Nhóm thử đã xóa. Sửa luôn lỗi thấy khi thử: 8 chuỗi trong `strings.xml` có dấu `"` không thoát nên Android bỏ mất dấu ngoặc (Nhóm, Ngân sách chung, Khoản vay), giờ là `\"`.
4. [ ] Thử với tài khoản thứ hai: tham gia bằng mã, chia tiền, ai trả ai, ghi nhận đã trả, rời nhóm.
5. [ ] Commit, push, PR vào `dev`.

**Chưa làm / giới hạn:** chỉ chia đều (chưa chia theo số tiền hoặc tỷ lệ riêng), chỉ VND. Khoản chi nhóm không tự thành giao dịch cá nhân. Thành viên có thể ghi `balances` sai qua API vì rule chưa đối chiếu với khoản chi (comment `shortcut:` trong rule). Hộp thoại thêm khoản chi không cuộn, hợp với nhóm khoảng chục người. Xóa nhóm quá 500 khoản chi một lần sẽ lỗi.

### Thứ tự sau đó

| Thứ tự | Issue | Ai | Vì sao |
|---|---|---|---|
| 2 | #9 Tổng quan · ✅ code xong | Bạn | Hóa ra không cần chờ #5: chỉ đọc dữ liệu đã có. Xem bước 2. |
| 3 | Báo cáo & biểu đồ (**issue mới**) · ✅ xong, nhóm 3 xong hết | Bạn | Xem bước 3 và 4. |
| 2–3 | #7 Gợi ý danh mục · ✅ xong (PR #24) | Partner | Xem mục 2. |
| 3–4 | #8 Đa tiền tệ · ✅ xong (PR #24) | Partner | Xem mục 2. Database version 5. |
| 4 | Nợ & khoản vay (**issue mới**) · ✅ code xong | Bạn | Xem bước 6. Database version 3. |
| 5 | #18 Nhắc thanh toán · ✅ code xong | Bạn | Xem bước 7. Database version 4. |
| 3b | Cài đặt & bảo mật (**issue mới**) · ✅ dark mode, khóa app, sao lưu/khôi phục, màu chủ đạo, xuất toàn bộ xong | Bạn | Xem bước 5, 6, 7. Ngôn ngữ Anh để sau vì đụng chuỗi trong file của partner. |
| 7 | Đồng bộ Firebase + sao lưu (**issue mới**) · ✅ code xong | Bạn | Xem bước 8 và 9. |
| 8 | Nhóm/chia tiền, chia sẻ ngân sách, chatbot AI (vẫn thuộc phần II) · ✅ code xong | Bạn | Xem bước 10, 11, 12. |
| 9 | **Phần III – mở rộng** (AI dự đoán, OCR, 50/30/20, đầu tư, liên kết ngân hàng) | | ⏸️ Chỉ làm sau khi phần II xong. Xem bảng ở mục 3, phần III. |

**Các issue nên tạo thêm trên GitHub:** Báo cáo & biểu đồ, Nợ & khoản vay, Nhắc thanh toán, Cài đặt & bảo mật, Đồng bộ & sao lưu. Hiện tại danh sách issue mới phủ khoảng 1/3 đề bài.

### Lưu ý về chia việc (rubric phần vấn đáp)

Chia như bảng trên thì mỗi người có một mảng rõ ràng: partner nắm **giao dịch** (#5, #7, #8), bạn nắm **ngân sách – tổng quan – báo cáo**. Cả hai đều code, ít đụng file nhau, và mỗi người tự giải thích được phần mình. Báo cáo (3 điểm) nên viết dần song song, mỗi người viết phần chức năng mình làm, không để dồn cuối kỳ.
