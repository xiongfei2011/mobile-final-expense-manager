# Nâng cấp cấu trúc database (migration)

App lưu dữ liệu bằng **Room**, chạy trên SQLite. Khi một bản app mới đổi cấu trúc bảng mà không có migration, người dùng cập nhật app sẽ bị crash hoặc **mất hết dữ liệu**. Tài liệu này là quy trình bắt buộc mỗi khi sửa một entity.

## Các file liên quan

| File | Vai trò |
|---|---|
| `data/local/AppDatabase.java` | Hằng `VERSION` là phiên bản hiện tại của cấu trúc database |
| `data/local/Migrations.java` | Danh sách các migration, đăng ký trong `Migrations.ALL` |
| `app/schemas/.../<version>.json` | Room tự sinh mỗi lần build: ảnh chụp cấu trúc database của từng phiên bản. **Phải commit** |
| `androidTest/.../MigrationTest.java` | Test chứng minh dữ liệu cũ còn nguyên sau khi nâng cấp |

## Khi nào cần migration?

Cần migration khi **thay đổi bất kỳ thứ gì Room lưu xuống database**:
- Thêm, xóa hoặc đổi tên cột, tức là field trong class `...Entity`
- Thêm hoặc xóa bảng, tức là thêm hoặc xóa entity trong `@Database(entities = ...)`
- Thêm hoặc xóa index, khóa ngoại, đổi `@NonNull`

**Không** cần migration khi chỉ sửa DAO (thêm `@Query` mới), Repository hay giao diện.

## Quy trình 5 bước

Ví dụ: thêm cột `inputMethod` vào bảng `transactions`.

**1. Sửa entity**
```java
// TransactionEntity.java
@NonNull
public String inputMethod = "MANUAL";
```

**2. Tăng phiên bản** trong `AppDatabase.java`
```java
public static final int VERSION = 2;   // trước đó là 1
```

**3. Viết migration** trong `Migrations.java` rồi thêm vào `ALL`
```java
static final Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(@NonNull SupportSQLiteDatabase db) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN inputMethod TEXT NOT NULL DEFAULT 'MANUAL'");
    }
};

public static final Migration[] ALL = {MIGRATION_1_2};
```
Cột `NOT NULL` mới **phải có `DEFAULT`**, để các dòng cũ có giá trị.

**4. Build để Room sinh file `app/schemas/.../2.json`**, rồi commit file đó cùng code.
Không sửa tay hay xóa các file `.json` cũ: migration test dựa vào chúng.

**5. Thêm test** trong `MigrationTest.java`
```java
@Test
public void migrate1To2KeepsTransactions() throws Exception {
    try (SupportSQLiteDatabase v1 = helper.createDatabase(DB_NAME, 1)) {
        v1.execSQL("INSERT INTO categories ...");      // dữ liệu kiểu cũ
        v1.execSQL("INSERT INTO transactions ...");
    }
    SupportSQLiteDatabase v2 = helper.runMigrationsAndValidate(DB_NAME, 2, true, Migrations.MIGRATION_1_2);
    // Đọc lại bằng SQL và kiểm tra dòng cũ còn nguyên, cột mới có giá trị 'MANUAL'
}
```
Chạy test trên emulator:
```bash
./gradlew connectedDebugAndroidTest
```

## Đổi kiểu phức tạp (đổi tên cột, đổi kiểu, xóa cột)

SQLite không đổi kiểu cột trực tiếp được. Làm theo 4 bước, trong cùng một migration:
1. `CREATE TABLE transactions_new (...)`: copy câu lệnh `createSql` từ file schema `.json` của phiên bản mới.
2. `INSERT INTO transactions_new (...) SELECT ... FROM transactions`: chép dữ liệu cũ sang.
3. `DROP TABLE transactions`
4. `ALTER TABLE transactions_new RENAME TO transactions`, rồi tạo lại các index.

Đổi đơn giản (thêm bảng, thêm cột có default) cũng có thể dùng `@AutoMigration(from = 1, to = 2)` trong `@Database`. Room tự sinh code từ hai file schema, nhưng vẫn phải có test.

## Những điều cấm

- **Không dùng `fallbackToDestructiveMigration()`**: lệnh này xóa sạch dữ liệu người dùng khi thiếu migration.
- **Không sửa migration đã phát hành.** Muốn sửa thì thêm migration mới với phiên bản tiếp theo.
- **Không giảm `VERSION`.**
- **Không đổi tên bảng hay cột trong entity** mà không có migration tương ứng.
- Hai người cùng đổi schema trên hai nhánh: người merge sau phải đổi lại số phiên bản cho nối tiếp nhau (ví dụ 2 thì thành 3), rồi build lại để sinh file schema mới.
