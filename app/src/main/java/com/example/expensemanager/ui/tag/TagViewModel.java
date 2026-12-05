package com.example.expensemanager.ui.tag;

import com.example.expensemanager.R;
import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.repository.TagRepository;

import java.util.List;

public class TagViewModel extends AndroidViewModel {
    private final TagRepository tagRepository;
    private final LiveData<List<TagEntity>> allTags;
    private final MutableLiveData<String> messageEvent = new MutableLiveData<>();

    public TagViewModel(@NonNull Application application) {
        super(application);
        tagRepository = TagRepository.getInstance(application);
        allTags = tagRepository.observeAll();
    }

    public LiveData<List<TagEntity>> getAllTags() {
        return allTags;
    }

    public LiveData<String> getMessageEvent() {
        return messageEvent;
    }

    public void createTag(String name) {
        tagRepository.add(name, report(tag -> getApplication().getString(R.string.tag_created, tag.name)));
    }

    public void deleteTag(TagEntity tag) {
        tagRepository.delete(tag.id, report(ignored -> getApplication().getString(R.string.tag_deleted, tag.name)));
    }

    public void detachTagFromTransaction(String transactionId, String tagId) {
        tagRepository.detach(transactionId, tagId, report(ignored -> null));
    }

    private <T> RepositoryCallback<T> report(java.util.function.Function<T, String> successMessage) {
        return new RepositoryCallback<T>() {
            @Override
            public void onSuccess(T result) {
                String message = successMessage.apply(result);
                if (message != null) {
                    messageEvent.setValue(message);
                }
            }

            @Override
            public void onError(Exception error) {
                messageEvent.setValue(error.getMessage());
            }
        };
    }
}
