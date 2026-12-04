package com.example.expensemanager.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.expensemanager.data.model.ExchangeRateEntity;

import java.util.List;

@Dao
public interface ExchangeRateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<ExchangeRateEntity> rates);

    @Query("SELECT * FROM exchange_rates ORDER BY currency")
    LiveData<List<ExchangeRateEntity>> observeAll();

    @Query("SELECT * FROM exchange_rates ORDER BY currency")
    List<ExchangeRateEntity> getAll();

    @Nullable
    @Query("SELECT * FROM exchange_rates WHERE currency = :currency")
    ExchangeRateEntity findByCurrency(String currency);

    @Query("SELECT COALESCE(MAX(updatedAt), 0) FROM exchange_rates")
    long lastUpdatedAt();
}
