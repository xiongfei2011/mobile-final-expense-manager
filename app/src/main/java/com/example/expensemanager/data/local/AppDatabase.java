package com.example.expensemanager.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.expensemanager.data.local.dao.CategoryDao;
import com.example.expensemanager.data.local.dao.TagDao;
import com.example.expensemanager.data.local.dao.TransactionDao;
import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionTagCrossRef;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {Category.class, Tag.class, Transaction.class, TransactionTagCrossRef.class},
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract CategoryDao categoryDao();
    public abstract TagDao tagDao();
    public abstract TransactionDao transactionDao();

    private static volatile AppDatabase INSTANCE;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(4);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "expense_manager_db"
                            )
                            .addCallback(sRoomDatabaseCallback)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    private static final RoomDatabase.Callback sRoomDatabaseCallback = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            databaseWriteExecutor.execute(() -> {
                CategoryDao dao = INSTANCE.categoryDao();
                dao.insert(new Category("Ăn uống", "EXPENSE", true));
                dao.insert(new Category("Di chuyển", "EXPENSE", true));
                dao.insert(new Category("Mua sắm", "EXPENSE", true));
                dao.insert(new Category("Hóa đơn", "EXPENSE", true));
                dao.insert(new Category("Khác (Chi)", "EXPENSE", true));

                dao.insert(new Category("Lương", "INCOME", true));
                dao.insert(new Category("Thưởng", "INCOME", true));
                dao.insert(new Category("Đầu tư", "INCOME", true));
                dao.insert(new Category("Khác (Thu)", "INCOME", true));
            });
        }
    };
}