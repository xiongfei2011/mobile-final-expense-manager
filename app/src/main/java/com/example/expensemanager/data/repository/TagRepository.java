package com.example.expensemanager.data.repository;

import com.example.expensemanager.R;
import com.example.expensemanager.ExpenseApp;
import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.TagDao;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.util.AppExecutors;

import java.util.List;
import java.util.Locale;

public class TagRepository extends BaseRepository {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");
    private static volatile TagRepository instance;

    private final TagDao dao;

    public TagRepository(AppDatabase db, AppExecutors executors) {
        super(db, executors);
        this.dao = db.tagDao();
    }

    public static TagRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (TagRepository.class) {
                if (instance == null) {
                    instance = new TagRepository(
                            AppDatabase.getInstance(context), AppExecutors.getInstance());
                }
            }
        }
        return instance;
    }

    public LiveData<List<TagEntity>> observeAll() {
        return dao.observeAll(LocalUser.ID);
    }

    public void add(String rawName, @Nullable RepositoryCallback<TagEntity> callback) {
        long now = now();
        TagEntity tag = new TagEntity();
        tag.id = newId();
        tag.userId = LocalUser.ID;
        tag.name = rawName == null ? "" : rawName.trim();
        tag.createdAt = now;
        tag.updatedAt = now;
        runInBackground(() -> {
            require(!tag.name.isEmpty() && tag.name.length() <= 20, ExpenseApp.text(R.string.err_tag_name_length));
            String name = tag.name.toLowerCase(VIETNAMESE);
            for (TagEntity other : dao.getAll(LocalUser.ID)) {
                require(!other.name.toLowerCase(VIETNAMESE).equals(name),
                        ExpenseApp.text(R.string.err_tag_exists, tag.name));
            }
            dao.insert(tag);
            return tag;
        }, callback);
    }

    /** Removes the tag from every transaction; the transactions themselves stay (section 4.2). */
    public void delete(String tagId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            TagEntity tag = dao.findById(tagId);
            require(tag != null && !tag.isDeleted && LocalUser.ID.equals(tag.userId), ExpenseApp.text(R.string.err_tag_missing));
            tag.isDeleted = true;
            tag.updatedAt = now();
            dao.update(tag);
            dao.detachFromAllTransactions(tagId);
            return null;
        }, callback);
    }

    public void detach(String transactionId, String tagId, @Nullable RepositoryCallback<Void> callback) {
        runInBackground(() -> {
            dao.detach(transactionId, tagId);
            dao.touchTransaction(transactionId, now());
            return null;
        }, callback);
    }
}
