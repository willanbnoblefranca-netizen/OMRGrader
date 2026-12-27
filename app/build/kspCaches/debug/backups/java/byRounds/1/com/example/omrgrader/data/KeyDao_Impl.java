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
public final class KeyDao_Impl implements KeyDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<AnswerKey> __insertionAdapterOfAnswerKey;

  private final SharedSQLiteStatement __preparedStmtOfDeleteForExam;

  public KeyDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfAnswerKey = new EntityInsertionAdapter<AnswerKey>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `answer_keys` (`examId`,`setCode`,`answers`) VALUES (?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AnswerKey entity) {
        statement.bindLong(1, entity.getExamId());
        statement.bindString(2, entity.getSetCode());
        statement.bindString(3, entity.getAnswers());
      }
    };
    this.__preparedStmtOfDeleteForExam = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM answer_keys WHERE examId = ?";
        return _query;
      }
    };
  }

  @Override
  public Object upsertAll(final List<AnswerKey> list,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfAnswerKey.insert(list);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteForExam(final long examId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteForExam.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, examId);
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
          __preparedStmtOfDeleteForExam.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<AnswerKey>> forExam(final long examId) {
    final String _sql = "SELECT * FROM answer_keys WHERE examId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, examId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"answer_keys"}, new Callable<List<AnswerKey>>() {
      @Override
      @NonNull
      public List<AnswerKey> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfExamId = CursorUtil.getColumnIndexOrThrow(_cursor, "examId");
          final int _cursorIndexOfSetCode = CursorUtil.getColumnIndexOrThrow(_cursor, "setCode");
          final int _cursorIndexOfAnswers = CursorUtil.getColumnIndexOrThrow(_cursor, "answers");
          final List<AnswerKey> _result = new ArrayList<AnswerKey>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AnswerKey _item;
            final long _tmpExamId;
            _tmpExamId = _cursor.getLong(_cursorIndexOfExamId);
            final String _tmpSetCode;
            _tmpSetCode = _cursor.getString(_cursorIndexOfSetCode);
            final String _tmpAnswers;
            _tmpAnswers = _cursor.getString(_cursorIndexOfAnswers);
            _item = new AnswerKey(_tmpExamId,_tmpSetCode,_tmpAnswers);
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
  public Object forExamOnce(final long examId,
      final Continuation<? super List<AnswerKey>> $completion) {
    final String _sql = "SELECT * FROM answer_keys WHERE examId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, examId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<AnswerKey>>() {
      @Override
      @NonNull
      public List<AnswerKey> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfExamId = CursorUtil.getColumnIndexOrThrow(_cursor, "examId");
          final int _cursorIndexOfSetCode = CursorUtil.getColumnIndexOrThrow(_cursor, "setCode");
          final int _cursorIndexOfAnswers = CursorUtil.getColumnIndexOrThrow(_cursor, "answers");
          final List<AnswerKey> _result = new ArrayList<AnswerKey>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AnswerKey _item;
            final long _tmpExamId;
            _tmpExamId = _cursor.getLong(_cursorIndexOfExamId);
            final String _tmpSetCode;
            _tmpSetCode = _cursor.getString(_cursorIndexOfSetCode);
            final String _tmpAnswers;
            _tmpAnswers = _cursor.getString(_cursorIndexOfAnswers);
            _item = new AnswerKey(_tmpExamId,_tmpSetCode,_tmpAnswers);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object find(final long examId, final String setCode,
      final Continuation<? super AnswerKey> $completion) {
    final String _sql = "SELECT * FROM answer_keys WHERE examId = ? AND setCode = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, examId);
    _argIndex = 2;
    _statement.bindString(_argIndex, setCode);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<AnswerKey>() {
      @Override
      @Nullable
      public AnswerKey call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfExamId = CursorUtil.getColumnIndexOrThrow(_cursor, "examId");
          final int _cursorIndexOfSetCode = CursorUtil.getColumnIndexOrThrow(_cursor, "setCode");
          final int _cursorIndexOfAnswers = CursorUtil.getColumnIndexOrThrow(_cursor, "answers");
          final AnswerKey _result;
          if (_cursor.moveToFirst()) {
            final long _tmpExamId;
            _tmpExamId = _cursor.getLong(_cursorIndexOfExamId);
            final String _tmpSetCode;
            _tmpSetCode = _cursor.getString(_cursorIndexOfSetCode);
            final String _tmpAnswers;
            _tmpAnswers = _cursor.getString(_cursorIndexOfAnswers);
            _result = new AnswerKey(_tmpExamId,_tmpSetCode,_tmpAnswers);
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
