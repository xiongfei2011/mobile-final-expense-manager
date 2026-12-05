# Thiết kế dữ liệu và quy tắc tính toán

Đây là tài liệu thống nhất cho cả nhóm trước khi triển khai chức năng. Ai thấy cần đổi điểm nào thì comment trên issue. Sau khi chốt, mọi model, DAO và màn hình đều làm theo tài liệu này.

## Tóm tắt nhanh

| Chủ đề | Thống nhất |
|---|---|
| ID | **UUID**, sinh trên máy bằng `UUID.randomUUID().toString()`, lưu kiểu `String` |
| Xóa | Xóa mềm bằng `isDeleted = true`. Quy tắc cho từng bảng ở mục 4 |
| Số tiền | Số nguyên `long` theo **đơn vị nhỏ nhất** của tiền tệ. **Không dùng `double`/`float` cho tiền** |
| Tiền tệ | Tiền gốc của app là **VND**. Giao dịch ngoại tệ được quy đổi sang VND lúc lưu theo tỷ giá tự cập nhật |
| Ngày giờ | Thời điểm lưu `long` (epoch milliseconds). Ngày không có giờ lưu `"yyyy-MM-dd"`. Múi giờ cố định `Asia/Ho_Chi_Minh` |
| Báo cáo thu–chi cá nhân | **Chỉ cộng bảng `transactions`** |
| Khoản vay | Tiền gốc **không** phải thu hoặc chi. Chỉ **tiền lãi** được tính |
| Quỹ nhóm | **Góp quỹ** tính là chi cá nhân. **Chi từ quỹ** không tính vào cá nhân nữa |

---

## 1. Các đối tượng dữ liệu

| Đối tượng | Bảng | Ghi chú |
|---|---|---|
| Người dùng | `users` | Gồm luôn các cài đặt cá nhân |
| Danh mục | `categories` | Gồm danh mục mặc định và danh mục người dùng tự tạo |
| Thẻ (tag) | `tags` | Nối với giao dịch qua bảng `transaction_tags` |
| Giao dịch | `transactions` | Thu và chi cá nhân |
| Ngân sách | `budgets` | Ngân sách cá nhân hoặc của nhóm |
| Khoản nợ/vay | `debts` | Đi vay hoặc cho vay |
| Lần trả nợ | `debt_payments` | |
| Nhắc thanh toán | `reminders` | |
| Nhóm | `groups` | Có thêm `group_members` (thành viên) và `group_transactions` (góp/chi quỹ chung). **Chưa làm bằng Room:** app làm Nhóm/chia tiền trên Firestore, xem "Nhóm chia tiền" ở mục đồng bộ |
| *(phụ)* Tỷ giá | `exchange_rates` | Lưu tỷ giá tự cập nhật để dùng cả khi offline |

> Class Java cho giao dịch đặt là `TransactionEntity` để không trùng với annotation `@Transaction` của Room.

### Trường chung

Mọi bảng có `id` đều có thêm các trường sau:

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `id` | UUID (`String`) | ✔ | Khóa chính |
| `createdAt` | `long` | ✔ | Thời điểm tạo |
| `updatedAt` | `long` | ✔ | Cập nhật mỗi lần sửa. Khi đồng bộ Firebase, bản có `updatedAt` mới hơn sẽ được giữ |
| `isDeleted` | `boolean` | ✔ | Mặc định `false`. Mọi màn hình chỉ hiện dữ liệu có `isDeleted = false` |

---

## 2. Sơ đồ quan hệ (ERD)

```mermaid
erDiagram
    users ||--o{ categories : "tạo"
    users ||--o{ tags : "tạo"
    users ||--o{ transactions : "ghi"
    categories ||--o{ transactions : "phân loại"
    transactions ||--o{ transaction_tags : "có"
    tags ||--o{ transaction_tags : "gắn vào"

    users |o--o{ budgets : "đặt"
    groups |o--o{ budgets : "đặt"
    categories |o--o{ budgets : "giới hạn"

    users ||--o{ debts : "ghi"
    debts ||--o{ debt_payments : "trả dần"
    debt_payments |o--o| transactions : "tạo giao dịch lãi"

    users ||--o{ reminders : "đặt"
    debts |o--o{ reminders : "nhắc trả"
    categories |o--o{ reminders : "gợi ý"

    users ||--o{ groups : "tạo"
    groups ||--|{ group_members : "có"
    users ||--o{ group_members : "tham gia"
    groups ||--o{ group_transactions : "có"
    users ||--o{ group_transactions : "góp / chi"
    categories |o--o{ group_transactions : "phân loại"
    group_transactions |o--o| transactions : "tạo giao dịch góp/hoàn quỹ"

    users {
        UUID id PK
        String name
        String email
        String phone
        String firebaseUid
        String displayCurrency
        String language
        String themeMode
        boolean appLockEnabled
    }
    categories {
        UUID id PK
        UUID userId FK "null = mặc định"
        String name
        String type "INCOME | EXPENSE"
        String icon
        String color
    }
    tags {
        UUID id PK
        UUID userId FK
        String name
    }
    transactions {
        UUID id PK
        UUID userId FK
        UUID categoryId FK
        String type "INCOME | EXPENSE"
        long amount
        String currency
        long amountVnd
        String note
        long date
        boolean isHidden
    }
    transaction_tags {
        UUID transactionId PK
        UUID tagId PK
    }
    exchange_rates {
        String currency PK
        String rateToVnd
        long updatedAt
    }
    budgets {
        UUID id PK
        UUID userId FK
        UUID groupId FK
        UUID categoryId FK
        long limitAmount
        String month "yyyy-MM"
    }
    debts {
        UUID id PK
        UUID userId FK
        String type "BORROW | LEND"
        String personName
        long amount
        double interestRate "%/năm"
        String startDate
        String dueDate
    }
    debt_payments {
        UUID id PK
        UUID debtId FK
        long amount "tiền gốc"
        long interestAmount
        long paidDate
        UUID transactionId FK
    }
    reminders {
        UUID id PK
        UUID userId FK
        String title
        String type
        long amount
        UUID categoryId FK
        UUID debtId FK
        String dueDate
        String repeat
        String channel
        boolean isActive
    }
    groups {
        UUID id PK
        String name
        UUID createdBy FK
    }
    group_members {
        UUID groupId PK
        UUID userId PK
        String role "OWNER | MEMBER"
    }
    group_transactions {
        UUID id PK
        UUID groupId FK
        UUID userId FK
        String type "CONTRIBUTE | EXPENSE | REFUND"
        long amount
        UUID categoryId FK
        String note
        long date
        UUID transactionId FK
    }
```

<details>
<summary>Mã PlantUML của cùng sơ đồ (mở ra để copy)</summary>

```plantuml
@startuml ExpenseManager_ERD
hide circle
skinparam linetype ortho
skinparam shadowing false
skinparam class {
  BackgroundColor #FFFFFF
  BorderColor #0F766E
  HeaderBackgroundColor #CCFBF1
}

entity "users" as users {
  * id : UUID <<PK>>
  --
  * name : String
    email : String
    phone : String
    firebaseUid : String
  * displayCurrency : String
  * language : String
  * themeMode : String
  * appLockEnabled : boolean
}

entity "categories" as categories {
  * id : UUID <<PK>>
  --
    userId : UUID <<FK>> (null = mặc định)
  * name : String
  * type : INCOME | EXPENSE
  * icon : String
  * color : String
}

entity "tags" as tags {
  * id : UUID <<PK>>
  --
  * userId : UUID <<FK>>
  * name : String
}

entity "transactions" as transactions {
  * id : UUID <<PK>>
  --
  * userId : UUID <<FK>>
  * categoryId : UUID <<FK>>
  * type : INCOME | EXPENSE
  * amount : long
  * currency : String
  * amountVnd : long
    note : String
  * date : long
  * isHidden : boolean
}

entity "transaction_tags" as transaction_tags {
  * transactionId : UUID <<PK, FK>>
  * tagId : UUID <<PK, FK>>
}

entity "exchange_rates" as exchange_rates {
  * currency : String <<PK>>
  --
  * rateToVnd : String
  * updatedAt : long
}

entity "budgets" as budgets {
  * id : UUID <<PK>>
  --
    userId : UUID <<FK>>
    groupId : UUID <<FK>>
    categoryId : UUID <<FK>>
  * limitAmount : long
  * month : String (yyyy-MM)
}

entity "debts" as debts {
  * id : UUID <<PK>>
  --
  * userId : UUID <<FK>>
  * type : BORROW | LEND
  * personName : String
  * amount : long
  * interestRate : double (%/năm)
  * startDate : String
    dueDate : String
    note : String
}

entity "debt_payments" as debt_payments {
  * id : UUID <<PK>>
  --
  * debtId : UUID <<FK>>
  * amount : long (tiền gốc)
  * interestAmount : long
  * paidDate : long
    transactionId : UUID <<FK>>
}

entity "reminders" as reminders {
  * id : UUID <<PK>>
  --
  * userId : UUID <<FK>>
  * title : String
  * type : BILL | CREDIT_CARD | INSTALLMENT | DEBT
    amount : long
    categoryId : UUID <<FK>>
    debtId : UUID <<FK>>
  * dueDate : String
  * repeat : NONE | MONTHLY | YEARLY
  * channel : APP | EMAIL | SMS
  * isActive : boolean
}

entity "groups" as groups {
  * id : UUID <<PK>>
  --
  * name : String
  * createdBy : UUID <<FK>>
}

entity "group_members" as group_members {
  * groupId : UUID <<PK, FK>>
  * userId : UUID <<PK, FK>>
  --
  * role : OWNER | MEMBER
}

entity "group_transactions" as group_transactions {
  * id : UUID <<PK>>
  --
  * groupId : UUID <<FK>>
  * userId : UUID <<FK>>
  * type : CONTRIBUTE | EXPENSE | REFUND
  * amount : long
    categoryId : UUID <<FK>>
    note : String
  * date : long
    transactionId : UUID <<FK>>
}

users ||--o{ categories
users ||--o{ tags
users ||--o{ transactions
categories ||--o{ transactions
transactions ||--o{ transaction_tags
tags ||--o{ transaction_tags

users |o--o{ budgets
groups |o--o{ budgets
categories |o--o{ budgets

users ||--o{ debts
debts ||--o{ debt_payments
debt_payments |o--o| transactions : lãi

users ||--o{ reminders
categories |o--o{ reminders
debts |o--o{ reminders

users ||--o{ groups : tạo
groups ||--|{ group_members
users ||--o{ group_members
groups ||--o{ group_transactions
users ||--o{ group_transactions
categories |o--o{ group_transactions
group_transactions |o--o| transactions : góp/hoàn quỹ
@enduml
```

</details>

---

## 3. Mô tả từng bảng

Ký hiệu: ✔ là bắt buộc, để trống là có thể `null`. Các trường chung (`id`, `createdAt`, `updatedAt`, `isDeleted`) không nhắc lại.

### 3.1 `users` – Người dùng

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `name` | String | ✔ | 1–50 ký tự |
| `email` | String | | Dùng để gửi báo cáo và nhắc qua email |
| `phone` | String | | Dùng để nhắc qua SMS |
| `firebaseUid` | String | | ID tài khoản Google/Firebase, có sau khi đăng nhập để đồng bộ |
| `displayCurrency` | String | ✔ | Tiền tệ hiển thị trong báo cáo, mặc định `"VND"` |
| `language` | String | ✔ | `"vi"` hoặc `"en"`, mặc định `"vi"` |
| `themeMode` | String | ✔ | `LIGHT` \| `DARK` \| `SYSTEM`, mặc định `SYSTEM` |
| `appLockEnabled` | boolean | ✔ | Khóa app bằng mã PIN hoặc vân tay, mặc định `false` |

### 3.2 `categories` – Danh mục

Hiện app **chưa tạo bảng `users`**: mọi dòng dùng `userId = "local-user"` (`LocalUser.ID`). Đăng nhập (email + mật khẩu, hoặc số điện thoại + OTP) do **Firebase Authentication** giữ: `firebaseUid`, `email`, `phone` lấy từ `FirebaseAuth.getCurrentUser()`, không lưu vào Room. Các cài đặt (`themeMode`, `appLockEnabled`, màu chủ đạo) nằm trong SharedPreferences `settings`. Không đăng nhập thì app vẫn dùng bình thường. Đồng bộ **không cần** bảng này (xem dưới).

**Đồng bộ với Firestore** (`data/sync/CloudSync`, `SyncStore`): mỗi dòng của `categories` (chỉ danh mục tự tạo, `userId` khác null), `tags`, `debts`, `transactions`, `budgets`, `debt_payments`, `reminders` là một document `users/{firebaseUid}/{tên bảng}/{id}`, các field giống hệt cột trong Room, thêm `syncedAt` do server ghi. `transaction_tags` không có `updatedAt` nên không thành collection riêng: mỗi document giao dịch mang mảng `tagIds`, và gỡ thẻ khỏi giao dịch thì cập nhật `updatedAt` của giao dịch. Mỗi lần đồng bộ: **kéo về** các document có `syncedAt` mới hơn lần trước (từng bảng, cha trước con), dòng nào có `updatedAt` mới hơn bản trên máy thì ghi đè; rồi **đẩy lên** các dòng có `updatedAt` mới hơn lần đẩy trước. Hai máy cùng sửa một dòng thì bản có `updatedAt` sau thắng. Xóa mềm (`isDeleted`) cũng được đồng bộ, nên **không được xóa cứng** dòng nào của các bảng trên (trừ `transaction_tags`). `userId` vẫn là `"local-user"` trên mọi máy.

**Ngân sách chung** (`data/shared/SharedBudgetRepository`, màn hình Thêm → Ngân sách chung): không có bảng Room, chỉ nằm trên Firestore vì nhiều tài khoản cùng đọc ghi. Rule ở file `firestore.rules` trong repo.

| Document | Field |
|---|---|
| `sharedBudgets/{id}` (id cũng là **mã mời**) | `name`, `limitAmount` (VND/tháng), `ownerUid`, `memberUids` (mảng uid, để tìm "ngân sách của tôi"), `memberNames` (uid → tên hiển thị), `spent` (map `"yyyy-MM"` → tổng đã chi tháng đó), `createdAt` |
| `sharedBudgets/{id}/expenses/{id}` | `amountVnd`, `note`, `byUid`, `byName`, `date` (ms), `month` (`"yyyy-MM"`) |

Thêm hoặc xóa một khoản chi ghi luôn `spent.<tháng>` bằng `FieldValue.increment` trong cùng một batch, nên danh sách chỉ cần đọc document ngân sách. Quyền theo rule: thành viên đọc được, thêm khoản chi của chính mình, xóa khoản chi của mình; người tạo sửa tên/hạn mức, xóa khoản chi bất kỳ, xóa cả ngân sách; ai có mã thì tự thêm mình vào `memberUids`; thành viên (trừ người tạo) tự rời. Khoản chi chung **không** tự thành giao dịch cá nhân. Bảng `groups`/`budgets.groupId` (mục 3.10) không dùng ở đây.

**Nhóm chia tiền** (`data/shared/GroupRepository`, `GroupMath`, màn hình Thêm → Nhóm): cũng chỉ nằm trên Firestore, mời bằng mã như ngân sách chung (phần tham gia/rời dùng chung `Membership`). Thay cho thiết kế quỹ chung bằng Room ở mục 3.10.

| Document | Field |
|---|---|
| `groups/{id}` (id là **mã mời**) | `name`, `ownerUid`, `memberUids`, `memberNames`, `balances` (uid → số dư VND: dương là người khác nợ người này, âm là người này nợ; tổng luôn bằng 0), `createdAt` |
| `groups/{id}/expenses/{id}` | `amountVnd`, `note`, `paidByUid`, `paidByName`, `splitUids` (người cùng chia, giữ đúng thứ tự), `settlement` (true là "A đã trả B", khi đó `splitUids = [B]`), `byUid` (người ghi), `date` (ms) |

Một khoản chi chia đều cho `splitUids`, tiền lẻ (từng đồng) tính cho người đứng đầu danh sách. Thêm hoặc xóa khoản chi cộng/trừ `balances` bằng `FieldValue.increment` trong cùng batch. "Ai trả ai" tính trên máy từ `balances` (người nợ nhiều nhất trả người được nhận nhiều nhất, lặp lại), bấm vào một dòng thì ghi một khoản `settlement`. Rule: thành viên đọc, ghi khoản chi của mình với người trả và người chia đều là thành viên, xóa khoản mình ghi; người tạo đổi tên, xóa khoản bất kỳ, xóa nhóm; thành viên (trừ người tạo) chỉ rời được khi số dư bằng 0. Khoản chi nhóm **không** tự thành giao dịch cá nhân.

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `userId` | UUID | | `null` là **danh mục mặc định** của hệ thống. Có giá trị là danh mục người dùng tự tạo |
| `name` | String | ✔ | 1–30 ký tự, không trùng tên trong các danh mục cùng `type` của một người |
| `type` | String | ✔ | `INCOME` \| `EXPENSE` |
| `icon` | String | ✔ | Tên drawable |
| `color` | String | ✔ | `#RRGGBB` |

**Danh mục mặc định** có ID cố định để mọi máy dùng chung:

- **Chi:** Ăn uống `sys_food`, Đi lại `sys_transport`, Hóa đơn `sys_bills`, Mua sắm `sys_shopping`, Giáo dục `sys_education`, Giải trí `sys_entertainment`, Sức khỏe `sys_health`, **Lãi vay** `sys_interest_expense`, **Góp quỹ nhóm** `sys_group_contribute`, Khác `sys_other_expense`
- **Thu:** Lương `sys_salary`, Thưởng `sys_bonus`, **Lãi cho vay** `sys_interest_income`, **Hoàn quỹ nhóm** `sys_group_refund`, Khác `sys_other_income`

Bốn danh mục in đậm được hệ thống tự gắn vào các giao dịch do app tự tạo (mục 7), nên bắt buộc phải có.

### 3.3 `tags` và `transaction_tags` – Thẻ

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `userId` | UUID | ✔ | Thẻ luôn của riêng một người |
| `name` | String | ✔ | 1–20 ký tự, không trùng trong các thẻ của một người |

`transaction_tags` có khóa chính ghép (`transactionId`, `tagId`), không có trường chung. Một giao dịch gắn được nhiều thẻ, và một thẻ gắn được vào nhiều giao dịch.

### 3.4 `transactions` – Giao dịch

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `userId` | UUID | ✔ | Người ghi |
| `categoryId` | UUID | ✔ | `category.type` phải bằng `type` |
| `type` | String | ✔ | `INCOME` \| `EXPENSE` |
| `amount` | long | ✔ | **> 0**, theo đơn vị nhỏ nhất của `currency` (mục 5) |
| `currency` | String | ✔ | Mã ISO: `VND`, `USD`, `EUR`… |
| `amountVnd` | long | ✔ | Số tiền đã quy đổi sang VND, tính lúc lưu. Báo cáo dùng trường này |
| `note` | String | | Mô tả, tối đa 200 ký tự |
| `date` | long | ✔ | Thời điểm phát sinh (epoch ms) |
| `isHidden` | boolean | ✔ | Ẩn giao dịch nhạy cảm (chế độ riêng tư), mặc định `false`. Giao dịch ẩn **vẫn được tính** vào báo cáo, chỉ không hiện trong danh sách |

### 3.5 `exchange_rates` – Tỷ giá

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `currency` | String | ✔ | Khóa chính, ví dụ `"USD"` |
| `rateToVnd` | String | ✔ | 1 đơn vị tiền này bằng bao nhiêu VND, ví dụ `"25400"`. Lưu dạng chuỗi để đọc bằng `BigDecimal` |
| `updatedAt` | long | ✔ | Lần cập nhật gần nhất |

App tự tải tỷ giá mới mỗi ngày khi có mạng. Khi offline thì dùng tỷ giá lưu gần nhất.

### 3.6 `budgets` – Ngân sách

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `userId` | UUID | | **Có đúng một trong hai**: `userId` (ngân sách cá nhân) hoặc `groupId` (ngân sách nhóm) |
| `groupId` | UUID | | |
| `categoryId` | UUID | | Danh mục `EXPENSE`. `null` nghĩa là áp cho mọi khoản chi |
| `limitAmount` | long | ✔ | Hạn mức, > 0, tính bằng VND |
| `month` | String | ✔ | `"yyyy-MM"`, ví dụ `"2026-11"` |

Mỗi người hoặc nhóm chỉ có 1 ngân sách cho cùng một `categoryId` trong cùng một tháng. Số đã chi và số còn lại **không lưu**, mà tính khi hiển thị (mục 7.2).

### 3.7 `debts` – Khoản nợ/vay

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `userId` | UUID | ✔ | |
| `type` | String | ✔ | `BORROW` (mình đi vay) \| `LEND` (mình cho vay) |
| `personName` | String | ✔ | Tên người vay hoặc cho vay |
| `amount` | long | ✔ | Tiền gốc, > 0, VND |
| `interestRate` | double | ✔ | Lãi suất %/năm, `0` nếu không có lãi. Chỉ dùng để **gợi ý** tiền lãi (mục 7.3) |
| `startDate` | String | ✔ | `"yyyy-MM-dd"` |
| `dueDate` | String | | Hạn trả, ≥ `startDate` |
| `note` | String | | |

Trạng thái không lưu, mà tính ra:
- **Còn lại** = `amount − Σ debt_payments.amount`
- **Đã xong** khi còn lại = 0. **Quá hạn** khi còn lại > 0 và `dueDate` < hôm nay.

### 3.8 `debt_payments` – Lần trả nợ

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `debtId` | UUID | ✔ | |
| `amount` | long | ✔ | **Tiền gốc** trả lần này, ≥ 0. Tổng gốc đã trả không vượt quá `debts.amount` |
| `interestAmount` | long | ✔ | Tiền lãi trả lần này, ≥ 0. `amount + interestAmount` phải > 0 |
| `paidDate` | long | ✔ | Thời điểm trả |
| `transactionId` | UUID | | Giao dịch lãi do app tự tạo khi `interestAmount > 0` |

### 3.9 `reminders` – Nhắc thanh toán

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `userId` | UUID | ✔ | |
| `title` | String | ✔ | Ví dụ "Tiền internet" |
| `type` | String | ✔ | `BILL` (hóa đơn) \| `CREDIT_CARD` \| `INSTALLMENT` (trả góp) \| `DEBT` |
| `amount` | long | | Số tiền dự kiến, VND |
| `categoryId` | UUID | | Danh mục dùng khi tạo giao dịch |
| `debtId` | UUID | | Bắt buộc khi `type = DEBT` |
| `dueDate` | String | ✔ | Ngày đến hạn kỳ tới, `"yyyy-MM-dd"` |
| `repeat` | String | ✔ | `NONE` \| `MONTHLY` \| `YEARLY` |
| `channel` | String | ✔ | `APP` \| `EMAIL` \| `SMS`. EMAIL cần `users.email`, SMS cần `users.phone` |
| `isActive` | boolean | ✔ | |

Hiện app (database version 4) chỉ tạo `channel = APP`, vì chưa có tài khoản nên chưa có email/số điện thoại. Form chỉ có `BILL`, `CREDIT_CARD`, `INSTALLMENT`: khoản vay đã tự nhắc theo `debts.dueDate` (mục 9), nên chưa cần `DEBT`.

### 3.10 `groups`, `group_members`, `group_transactions` – Nhóm và quỹ chung

> **Không làm theo thiết kế này.** Nhóm/chia tiền đã làm trên Firestore (xem "Nhóm chia tiền" ở mục đồng bộ), vì các thành viên ở các máy khác nhau. Giữ lại phần dưới làm tư liệu.

**`groups`**

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `name` | String | ✔ | Ví dụ "Du lịch Đà Lạt" |
| `createdBy` | UUID | ✔ | Người tạo nhóm |

**`group_members`**: khóa chính ghép (`groupId`, `userId`).

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `groupId` | UUID | ✔ | |
| `userId` | UUID | ✔ | |
| `role` | String | ✔ | `OWNER` \| `MEMBER`. Mỗi nhóm có đúng 1 `OWNER`, ban đầu là người tạo |

**`group_transactions`** (quỹ chung, tiền tính bằng VND)

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| `groupId` | UUID | ✔ | |
| `userId` | UUID | ✔ | Người góp, người chi hoặc người nhận hoàn |
| `type` | String | ✔ | `CONTRIBUTE` (góp quỹ) \| `EXPENSE` (chi từ quỹ) \| `REFUND` (hoàn lại tiền thừa cho thành viên) |
| `amount` | long | ✔ | > 0 |
| `categoryId` | UUID | | Bắt buộc khi `type = EXPENSE` |
| `note` | String | | |
| `date` | long | ✔ | |
| `transactionId` | UUID | | Giao dịch cá nhân do app tự tạo khi góp hoặc hoàn quỹ |

**Số dư quỹ** = Σ CONTRIBUTE − Σ EXPENSE − Σ REFUND. Số dư không được âm: không cho chi hay hoàn vượt quá số tiền đang có trong quỹ.

---

## 4. Quan hệ, người sở hữu và cách xóa

### 4.1 Ai xem, ai sửa

| Dữ liệu | Người sở hữu | Ai xem | Ai sửa/xóa |
|---|---|---|---|
| Danh mục mặc định | Hệ thống | Mọi người | Không ai |
| Danh mục tự tạo, thẻ, giao dịch, khoản nợ, lần trả nợ, nhắc thanh toán, ngân sách cá nhân | Người tạo (`userId`) | Chỉ người tạo | Chỉ người tạo |
| Nhóm, thành viên | Trưởng nhóm (`OWNER`) | Thành viên nhóm | Trưởng nhóm |
| Góp/chi/hoàn quỹ, ngân sách nhóm | Nhóm | Thành viên nhóm | Người ghi hoặc trưởng nhóm |

### 4.2 Xóa dữ liệu đang được dùng

Nguyên tắc: luôn **xóa mềm** (`isDeleted = true`). Số tổng (đã chi, nợ còn lại, số dư quỹ) không lưu mà luôn tính lại, nên sau khi xóa không cần sửa số nào khác.

| Xóa | Đang được dùng bởi | Cách xử lý |
|---|---|---|
| Danh mục mặc định | — | **Không cho xóa** |
| Danh mục tự tạo | Giao dịch, ngân sách, nhắc, quỹ nhóm | Hỏi xác nhận. Chuyển mọi giao dịch, nhắc và khoản chi quỹ sang danh mục **"Khác"** cùng loại, xóa các ngân sách của danh mục đó, rồi xóa danh mục |
| Thẻ | Giao dịch | Xóa các dòng `transaction_tags` của thẻ. Giao dịch không bị ảnh hưởng |
| Giao dịch thường | Thẻ | Xóa giao dịch và các dòng `transaction_tags` của nó |
| Giao dịch do app tự tạo (lãi, góp quỹ, hoàn quỹ) | Lần trả nợ, quỹ nhóm | **Không cho xóa trực tiếp**. Phải xóa lần trả nợ hoặc dòng quỹ tương ứng, khi đó giao dịch bị xóa theo |
| Ngân sách | — | Xóa bình thường |
| Khoản nợ | Lần trả, nhắc | Hỏi xác nhận. Xóa luôn các lần trả và giao dịch lãi đi kèm. Nhắc liên quan được tắt (`isActive = false`) |
| Lần trả nợ | Giao dịch lãi | Xóa cả giao dịch lãi. Số nợ còn lại tự tăng lên |
| Nhắc thanh toán | — | Xóa bình thường. Các giao dịch đã tạo từ lời nhắc vẫn giữ |
| Dòng góp/hoàn quỹ | Giao dịch cá nhân | Xóa cả giao dịch cá nhân đi kèm. Không cho xóa nếu làm số dư quỹ bị âm |
| Nhóm | Thành viên, quỹ, ngân sách nhóm | Chỉ trưởng nhóm được xóa, và chỉ khi **số dư quỹ = 0** (hoàn hết tiền thừa trước). Lịch sử quỹ và giao dịch cá nhân góp/hoàn quỹ vẫn giữ |
| Thành viên rời nhóm | Lịch sử quỹ | Rời được bất cứ lúc nào, lịch sử vẫn giữ. Trưởng nhóm phải chuyển quyền trước khi rời |

---

## 5. Số tiền, độ chính xác và quy đổi tiền tệ

### 5.1 Lưu số tiền
- Dùng **`long`**, theo **đơn vị nhỏ nhất** của tiền tệ:
  - VND không có số lẻ: 120.000đ lưu `120000`.
  - USD có 2 số lẻ: 20,00 USD lưu `2000` (cent).
  - Số chữ số lẻ lấy bằng `Currency.getInstance(code).getDefaultFractionDigits()`.
- **Không dùng `double`/`float` cho tiền**, vì `0.1 + 0.2 = 0.30000000000000004`. Khi cần nhân chia (tỷ giá, %) thì dùng `BigDecimal`.
- Số tiền luôn **dương**. Thu hay chi, vay hay cho vay do trường `type` quyết định.
- Hiển thị bằng `NumberFormat.getCurrencyInstance(new Locale("vi", "VN"))`, ví dụ `1.902.658 ₫`.

### 5.2 Quy đổi khi lưu giao dịch ngoại tệ

```
amountVnd = làm tròn( amount / 10^(số chữ số lẻ) × rateToVnd )      (làm tròn HALF_UP)
```

```java
BigDecimal major = BigDecimal.valueOf(amount).movePointLeft(fractionDigits);
long amountVnd = major.multiply(new BigDecimal(rateToVnd))
        .setScale(0, RoundingMode.HALF_UP)
        .longValueExact();
```

| Nhập | `amount` | Tỷ giá | `amountVnd` |
|---|---|---|---|
| 120.000 VND | 120000 | 1 | **120.000** |
| 20,00 USD | 2000 | 25.400 | 20 × 25.400 = **508.000** |
| 9,99 USD | 999 | 25.400,5 | 253.750,995 → **253.751** |

`amountVnd` được **chốt lúc lưu**. Sau này tỷ giá đổi thì giao dịch cũ **không** tính lại, nên báo cáo tháng trước không bị thay đổi. Chỉ khi người dùng sửa chính giao dịch đó thì mới tính lại.

### 5.3 Đổi tiền tệ hiển thị
Mọi tổng đều tính bằng VND trước. Sau đó, nếu `displayCurrency` khác VND, chia cho tỷ giá **hiện tại** rồi làm tròn tới 2 số lẻ:

> Chênh lệch 13.197.342 ₫, hiển thị bằng USD (tỷ giá 25.400): 13.197.342 / 25.400 = **519,58 USD**

### 5.4 Phần trăm ngân sách
`% đã dùng = đã chi × 100 / hạn mức`. Mức **≥ 80%** thì cảnh báo "sắp vượt", **> 100%** thì cảnh báo "đã vượt".

---

## 6. Ngày, múi giờ và khoảng thời gian

### 6.1 Cách lưu
| Loại | Trường | Lưu |
|---|---|---|
| Thời điểm có giờ | `date`, `paidDate`, `createdAt`, `updatedAt` | `long` epoch ms |
| Ngày không có giờ | `startDate`, `dueDate` | `"yyyy-MM-dd"` |
| Tháng | `budgets.month` | `"yyyy-MM"` |

- Múi giờ cố định là **`Asia/Ho_Chi_Minh`** (UTC+7) cho mọi phép đổi và lọc.
- Dùng `java.time` (`minSdk` 31 đã có sẵn), không dùng `Date` hay `Calendar`.

### 6.2 Khoảng thời gian
Mọi khoảng đều lấy **từ thời điểm bắt đầu (tính cả) đến trước thời điểm kết thúc (không tính)**. Nhờ vậy không sót giao dịch lúc 23:59:59 và không tính trùng giao dịch lúc 00:00.

| Khoảng | Từ | Đến trước |
|---|---|---|
| Ngày | 00:00 ngày đó | 00:00 ngày hôm sau |
| Tuần | 00:00 **thứ Hai** | 00:00 thứ Hai tuần sau |
| Tháng | 00:00 ngày 1 | 00:00 ngày 1 tháng sau |

```java
ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
YearMonth month = YearMonth.of(2026, 11);
long from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
long to   = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
// SQL: WHERE date >= :from AND date < :to AND isDeleted = 0
```

**Ví dụ:** giao dịch lúc **01:30 ngày 01/11/2026** giờ Việt Nam (tức 18:30 ngày 31/10 giờ UTC) thuộc **tháng 11**. Nếu lọc nhầm theo UTC, nó sẽ rơi vào tháng 10.

### 6.3 Nhắc thanh toán lặp lại
- Khi bấm "Đã thanh toán", `dueDate` chuyển sang kỳ sau bằng `plusMonths(1)` hoặc `plusYears(1)`. Lời nhắc `NONE` thì tắt (`isActive = false`).
- Với lặp hằng tháng, app **chỉ cho chọn ngày 1–28**, để tháng nào cũng có ngày đó và ngày không bị trôi.

---

## 7. Ảnh hưởng đến tổng thu–chi (tránh tính trùng)

### 7.1 Quy tắc chính
**Báo cáo thu–chi cá nhân chỉ cộng `amountVnd` trong bảng `transactions`.** Các bảng khác (nợ, quỹ nhóm) không bao giờ được cộng thẳng vào báo cáo cá nhân. Khi cần, app tự tạo giao dịch tương ứng.

| Sự kiện | Tính vào thu–chi cá nhân? | App làm gì |
|---|---|---|
| Nhận lương, chi ăn uống… | ✔ | Người dùng tự ghi giao dịch |
| **Đi vay** hoặc **cho vay** tiền gốc | ✖ | Chỉ ghi `debts` |
| **Trả gốc** hoặc **thu gốc** | ✖ | Chỉ ghi `debt_payments.amount` |
| **Trả lãi** (khoản `BORROW`) | ✔ **Chi** | Tự tạo giao dịch `EXPENSE`, danh mục "Lãi vay" |
| **Thu lãi** (khoản `LEND`) | ✔ **Thu** | Tự tạo giao dịch `INCOME`, danh mục "Lãi cho vay" |
| **Góp quỹ** nhóm | ✔ **Chi** | Tự tạo giao dịch `EXPENSE`, danh mục "Góp quỹ nhóm" |
| **Chi từ quỹ** nhóm | ✖ | Chỉ ghi `group_transactions`, vì tiền đã được tính lúc góp |
| **Được hoàn quỹ** | ✔ **Thu** | Tự tạo giao dịch `INCOME`, danh mục "Hoàn quỹ nhóm" |
| Có lời nhắc thanh toán | ✖ | Chỉ là lời nhắc |
| Bấm "Đã thanh toán" trên lời nhắc | ✔ **Chi** | Tạo giao dịch `EXPENSE`. Nếu `type = DEBT` thì mở form trả nợ thay vì tạo giao dịch |

### 7.2 Công thức

```
Thu (tháng)        = Σ amountVnd của transactions INCOME  (của mình, trong tháng, chưa xóa)
Chi (tháng)        = Σ amountVnd của transactions EXPENSE (của mình, trong tháng, chưa xóa)
Chênh lệch         = Thu − Chi

Ngân sách cá nhân  : Đã chi = Σ amountVnd giao dịch EXPENSE trong tháng, cùng danh mục (hoặc tất cả nếu categoryId = null)
Ngân sách nhóm     : Đã chi = Σ amount của group_transactions EXPENSE trong tháng, cùng danh mục
                     Còn lại = limitAmount − Đã chi

Nợ còn lại         = debts.amount − Σ debt_payments.amount
Số dư quỹ nhóm     = Σ CONTRIBUTE − Σ EXPENSE − Σ REFUND
```

### 7.3 Gợi ý tiền lãi từ lãi suất
Khi nhập lần trả nợ, app **gợi ý** tiền lãi theo lãi đơn. Người dùng có thể sửa số này trước khi lưu.

```
Lãi gợi ý = làm tròn( nợ gốc còn lại × interestRate / 100 × số ngày từ lần trả trước (hoặc startDate) / 365 )
```

---

## 8. Ví dụ tổng hợp: tháng 11/2026

Người dùng **An**. Nhóm **"Du lịch Đà Lạt"** gồm An (trưởng nhóm), Bình và Cường.

### 8.1 Các sự kiện

| # | Ngày | Sự kiện | Ghi vào |
|---|---|---|---|
| 1 | 01/11 | Nhận lương 15.000.000 | `transactions` INCOME, Lương |
| 2 | 03/11 | Ăn trưa 120.000, gắn thẻ `congty` | `transactions` EXPENSE, Ăn uống, kèm `transaction_tags` |
| 3 | 05/11 | Mua sách 20 USD, tỷ giá 25.400 | `transactions` EXPENSE, Giáo dục, `amount = 2000`, `amountVnd = 508000` |
| 4 | 10/11 | Vay Bình 5.000.000, lãi 12%/năm | `debts` BORROW |
| 5 | 12/11 | Cho Dũng vay 1.000.000, không lãi | `debts` LEND |
| 6 | 15/11 | An, Bình, Cường mỗi người góp 1.000.000 vào quỹ Đà Lạt | 3 dòng CONTRIBUTE. Mỗi người có 1 giao dịch EXPENSE "Góp quỹ nhóm" 1.000.000 |
| 7 | 16–18/11 | Chi từ quỹ: khách sạn 1.200.000, ăn uống 800.000, xe khách 700.000 | 3 dòng `group_transactions` EXPENSE |
| 8 | 20/11 | Dũng trả An 400.000 tiền gốc | `debt_payments` (gốc 400.000, lãi 0) |
| 9 | 25/11 | An trả Bình 2.000.000 gốc. Lãi gợi ý 5.000.000 × 12% × 15/365 = 24.657,53 → **24.658** | `debt_payments` (gốc 2.000.000, lãi 24.658), kèm giao dịch EXPENSE "Lãi vay" 24.658 |
| 10 | 28/11 | Bấm "Đã thanh toán" lời nhắc Internet 250.000 | `transactions` EXPENSE, Hóa đơn. Lời nhắc chuyển `dueDate` sang 28/12 |
| 11 | 30/11 | Quỹ còn 300.000, hoàn mỗi người 100.000 | 3 dòng REFUND. Mỗi người có 1 giao dịch INCOME "Hoàn quỹ nhóm" 100.000 |

### 8.2 Thu–chi của An tháng 11

| Khoản | Thu | Chi |
|---|---:|---:|
| #1 Lương | 15.000.000 | |
| #2 Ăn trưa | | 120.000 |
| #3 Sách (20 USD) | | 508.000 |
| #6 Góp quỹ Đà Lạt | | 1.000.000 |
| #9 Lãi vay | | 24.658 |
| #10 Internet | | 250.000 |
| #11 Hoàn quỹ Đà Lạt | 100.000 | |
| #4, #5, #7, #8, gốc ở #9 | *không tính* | *không tính* |
| **Tổng** | **15.100.000** | **1.902.658** |
| **Chênh lệch** | **13.197.342** | |

Chuyến Đà Lạt thực tế tốn An 1.000.000 − 100.000 = **900.000**, đúng bằng 1/3 tổng chi của quỹ (2.700.000 / 3).

**Nếu tính sai** (cộng thêm khách sạn 1.200.000 và xe 700.000 mà An đã trả từ quỹ, cộng tiền vay 5.000.000 vào thu, cộng tiền trả gốc 2.000.000 vào chi), con số sẽ lệch hàng triệu đồng, vì cùng một khoản tiền bị tính hai lần.

### 8.3 Khoản nợ

| Khoản | Gốc | Đã trả gốc | Còn lại | Trạng thái |
|---|---:|---:|---:|---|
| Vay Bình (BORROW, 12%/năm) | 5.000.000 | 2.000.000 | 3.000.000 | Đang nợ |
| Cho Dũng vay (LEND) | 1.000.000 | 400.000 | 600.000 | Đang nợ |

### 8.4 Quỹ Đà Lạt

| | Số tiền |
|---|---:|
| Góp (3 × 1.000.000) | 3.000.000 |
| Chi (1.200.000 + 800.000 + 700.000) | − 2.700.000 |
| Hoàn (3 × 100.000) | − 300.000 |
| **Số dư quỹ** | **0** → nhóm có thể xóa hoặc kết thúc |

### 8.5 Ngân sách

| Ngân sách | Hạn mức | Đã chi | % | Trạng thái |
|---|---:|---:|---:|---|
| An – Ăn uống, 2026-11 | 2.000.000 | 120.000 | 6% | Bình thường |
| Nhóm Đà Lạt – Ăn uống, 2026-11 | 1.000.000 | 800.000 | 80% | ⚠️ **Sắp vượt** |

### 8.6 Kiểm tra chéo với tiền thật

Tiền của An thay đổi trong tháng:
`+15.000.000 − 120.000 − 508.000 + 5.000.000 − 1.000.000 − 1.000.000 + 400.000 − 2.024.658 − 250.000 + 100.000` = **+15.597.342**

Tính từ báo cáo:
`Chênh lệch 13.197.342 + nợ còn phải trả 3.000.000 − tiền cho vay chưa thu 600.000` = **15.597.342** ✔

Hai cách cho cùng một kết quả, chứng tỏ các quy tắc trên không bỏ sót và không tính trùng khoản nào.

---

## 9. Các tính năng không cần thêm bảng

Những tính năng sau chỉ đọc dữ liệu đã có, nên không cần thêm bảng:

- **Biểu đồ và so sánh xu hướng các tháng:** tính từ `transactions`.
- **Xuất PDF/Excel, gửi báo cáo email:** đọc `transactions`, `budgets`, `debts`. Email lấy ở `users.email`.
- **Gợi ý tiết kiệm (AI), cảnh báo chi bất thường:** phân tích `transactions` theo danh mục.
- **Đăng nhập, OTP, vân tay:** do Firebase Auth và `BiometricPrompt` xử lý. App chỉ lưu `firebaseUid`. Bật/tắt khóa ứng dụng, chế độ sáng/tối và màu chủ đạo lưu trong SharedPreferences (`AppSettings`) vì là cài đặt của từng máy, không nằm trong database.
- **Nhập bằng giọng nói:** chuyển giọng nói thành chữ, rồi điền vào form giao dịch như bình thường.
- **Sao lưu/khôi phục:** xuất cả file database ra một file `.db` rồi gửi qua bảng chia sẻ (Drive, mail…); khôi phục bằng cách chọn lại file đó, chỉ nhận file có `user_version` không mới hơn app. Đồng bộ tự động lên Firebase thuộc phần đồng bộ, làm sau.
- **Xuất toàn bộ giao dịch ra Excel (CSV):** đọc `transactions` từ trước tới nay, bỏ giao dịch đã ẩn.
- **Nhắc hạn trả nợ:** mỗi sáng (cùng lần kiểm tra với `reminders`) app đọc `debts.dueDate` và số còn lại, báo các khoản còn ≤ 3 ngày đến hạn hoặc đã quá hạn. Không cần dòng nào trong `reminders`; kiểu `DEBT` của `reminders` (mục 3.9) vẫn dùng khi người dùng muốn tự đặt lịch nhắc riêng.
