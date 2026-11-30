package com.example.expensemanager.data.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.dao.TagDao;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.TransactionTagCrossRef;
import java.util.List;

public class TagRepository {
    private final TagDao tagDao;

    public interface OperationCallback {
        void onSuccess();
        void onError(String message);
    }

    public TagRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application);
        this.tagDao = db.tagDao();
    }

    public LiveData<List<Tag>> getAllTags() {
        return tagDao.getAllTags();
    }

    public void createTag(String rawName, OperationCallback callback) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) {
            callback.onError("Tên thẻ không được để trống.");
            return;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (tagDao.countDuplicateTag(name) > 0) {
                callback.onError("Thẻ '#" + name + "' đã tồn tại.");
            } else {
                tagDao.insertTag(new Tag(name));
                callback.onSuccess();
            }
        });
    }

    public void deleteTag(Tag tag, OperationCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            tagDao.deleteTag(tag);
            callback.onSuccess();
        });
    }

    public void setTagsForTransaction(long transactionId, List<Long> tagIds) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            tagDao.clearTagsForTransaction(transactionId);
            for (Long tagId : tagIds) {
                tagDao.attachTagToTransaction(new TransactionTagCrossRef(transactionId, tagId));
            }
        });
    }

    public void removeTagFromTransaction(long transactionId, long tagId) {
        AppDatabase.databaseWriteExecutor.execute(() ->
                tagDao.detachTagFromTransaction(transactionId, tagId)
        );
    }
}