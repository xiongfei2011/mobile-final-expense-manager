package com.example.expensemanager.data.model;

import androidx.annotation.Nullable;

/** One transaction as the Report tab needs it: read-only, not a table. */
public class ReportRow {
    public long date;
    public String type;
    public String categoryId;
    public String categoryName;
    public String categoryColor;
    public long amountVnd;
    @Nullable
    public String note;
    public boolean isHidden;
}
