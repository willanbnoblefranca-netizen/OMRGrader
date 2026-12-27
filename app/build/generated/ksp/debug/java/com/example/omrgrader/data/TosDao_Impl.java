package com.example.omrgrader.data;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class TosDao_Impl implements TosDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Tos> __insertionAdapterOfTos;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  public TosDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTos = new EntityInsertionAdapter<Tos>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `tos` (`id`,`name`,`subject`,`totalItems`,`easyPct`,`modPct`,`hardPct`,`rowsJson`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Tos entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getSubject());
        statement.bindLong(4, entity.getTotalItems());
        statement.bindLong(5, entity.getEasyPct());
        statement.bindLong(6, entity.getModPct());
        statement.bindLong(7, entity.getHardPct());
        statement.bindString(8, entity.getRowsJson());
        statement.bindLong(9, entity.getCreatedAt());
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tos WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object upsert(final Tos t, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfTos.insertAndReturnId(t);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDelete.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Tos>> all() {
    final String _sql = "SELECT * FROM tos ORDER BY createdAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tos"}, new Callable<List<Tos>>() {
      @Override
      @NonNull
      public List<Tos> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfTotalItems = CursorUtil.getColumnIndexOrThrow(_cursor, "totalItems");
          final int _cursorIndexOfEasyPct = CursorUtil.getColumnIndexOrThrow(_cursor, "easyPct");
          final int _cursorIndexOfModPct = CursorUtil.getColumnIndexOrThrow(_cursor, "modPct");
          final int _cursorIndexOfHardPct = CursorUtil.getColumnIndexOrThrow(_cursor, "hardPct");
          final int _cursorIndexOfRowsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "rowsJson");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final List<Tos> _result = new ArrayList<Tos>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Tos _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpSubject;
            _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
            final int _tmpTotalItems;
            _tmpTotalItems = _cursor.getInt(_cursorIndexOfTotalItems);
            final int _tmpEasyPct;
            _tmpEasyPct = _cursor.getInt(_cursorIndexOfEasyPct);
            final int _tmpModPct;
            _tmpModPct = _cursor.getInt(_cursorIndexOfModPct);
            final int _tmpHardPct;
            _tmpHardPct = _cursor.getInt(_cursorIndexOfHardPct);
            final String _tmpRowsJson;
            _tmpRowsJson = _cursor.getString(_cursorIndexOfRowsJson);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new Tos(_tmpId,_tmpName,_tmpSubject,_tmpTotalItems,_tmpEasyPct,_tmpModPct,_tmpHardPct,_tmpRowsJson,_tmpCreatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object find(final long id, final Continuation<? super Tos> $completion) {
    final String _sql = "SELECT * FROM tos WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Tos>() {
      @Override
      @Nullable
      public Tos call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfTotalItems = CursorUtil.getColumnIndexOrThrow(_cursor, "totalItems");
          final int _cursorIndexOfEasyPct = CursorUtil.getColumnIndexOrThrow(_cursor, "easyPct");
          final int _cursorIndexOfModPct = CursorUtil.getColumnIndexOrThrow(_cursor, "modPct");
          final int _cursorIndexOfHardPct = CursorUtil.getColumnIndexOrThrow(_cursor, "hardPct");
          final int _cursorIndexOfRowsJson = CursorUtil.getColumnIndexOrThrow(_cursor, "rowsJson");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final Tos _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpSubject;
            _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
            final int _tmpTotalItems;
            _tmpTotalItems = _cursor.getInt(_cursorIndexOfTotalItems);
            final int _tmpEasyPct;
            _tmpEasyPct = _cursor.getInt(_cursorIndexOfEasyPct);
            final int _tmpModPct;
            _tmpModPct = _cursor.getInt(_cursorIndexOfModPct);
            final int _tmpHardPct;
            _tmpHardPct = _cursor.getInt(_cursorIndexOfHardPct);
            final String _tmpRowsJson;
            _tmpRowsJson = _cursor.getString(_cursorIndexOfRowsJson);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new Tos(_tmpId,_tmpName,_tmpSubject,_tmpTotalItems,_tmpEasyPct,_tmpModPct,_tmpHardPct,_tmpRowsJson,_tmpCreatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
