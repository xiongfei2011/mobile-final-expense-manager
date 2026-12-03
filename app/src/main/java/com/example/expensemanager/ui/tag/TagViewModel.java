package com.example.expensemanager.ui.tag;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.repository.TagRepository;
import java.util.List;

public class TagViewModel extends AndroidViewModel {
    private final TagRepository tagRepository;
    private final LiveData<List<Tag>> allTags;
    private final MutableLiveData<String> messageEvent = new MutableLiveData<>();

    public TagViewModel(@NonNull Application application) {
        super(application);
        tagRepository = new TagRepository(application);
        allTags = tagRepository.getAllTags();
    }

    public LiveData<List<Tag>> getAllTags() {
        return allTags;
    }

    public LiveData<String> getMessageEvent() {
        return messageEvent;
    }

    public void createTag(String name) {
        tagRepository.createTag(name, new TagRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                messageEvent.postValue("Đã tạo thẻ #" + name.trim());
            }

            @Override
            public void onError(String message) {
                messageEvent.postValue(message);
            }
        });
    }

    public void deleteTag(Tag tag) {
        tagRepository.deleteTag(tag, new TagRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                messageEvent.postValue("Đã xóa thẻ #" + tag.name);
            }

            @Override
            public void onError(String message) {
                messageEvent.postValue(message);
            }
        });
    }

    public void detachTagFromTransaction(long transactionId, long tagId) {
        tagRepository.removeTagFromTransaction(transactionId, tagId);
    }
}