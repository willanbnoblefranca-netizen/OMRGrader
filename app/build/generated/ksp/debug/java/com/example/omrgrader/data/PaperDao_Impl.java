package com.example.omrgrader.data;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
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
public final class PaperDao_Impl implements PaperDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<PaperItem> __insertionAdapterOfPaperItem;

  private final EntityDeletionOrUpdateAdapter<PaperItem> __updateAdapterOfPaperItem;

  private final SharedSQLiteStatement __preparedStmtOfDeleteForExam;

  public PaperDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfPaperItem = new EntityInsertionAdapter<PaperItem>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `paper_items` (`id`,`examId`,`setCode`,`position`,`topic`,`difficulty`,`text`,`optA`,`optB`,`optC`,`optD`,`optE`,`answer`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PaperItem entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getExamId());
        statement.bindString(3, entity.getSetCode());
        statement.bindLong(4, entity.getPosition());
        statement.bindString(5, entity.getTopic());
        statement.bindString(6, entity.getDifficulty());
        statement.bindString(7, entity.getText());
        statement.bindString(8, entity.getOptA());
        statement.bindString(9, entity.getOptB());
        statement.bindString(10, entity.getOptC());
        statement.bindString(11, entity.getOptD());
        statement.bindString(12, entity.getOptE());
        statement.bindString(13, entity.getAnswer());
      }
    };
    this.__updateAdapterOfPaperItem = new EntityDeletionOrUpdateAdapter<PaperItem>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `paper_items` SET `id` = ?,`examId` = ?,`setCode` = ?,`position` = ?,`topic` = ?,`difficulty` = ?,`text` = ?,`optA` = ?,`optB` = ?,`optC` = ?,`optD` = ?,`optE` = ?,`answer` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PaperItem entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getExamId());
        statement.bindString(3, entity.getSetCode());
        statement.bindLong(4, entity.getPosition());
        statement.bindString(5, entity.getTopic());
        statement.bindString(6, entity.getDifficulty());
        statement.bindString(7, entity.getText());
        statement.bindString(8, entity.getOptA());
        statement.bindString(9, entity.getOptB());
        statement.bindString(10, entity.getOptC());
        statement.bindString(11, entity.getOptD());
        statement.bindString(12, entity.getOptE());
        statement.bindString(13, entity.getAnswer());
        statement.bindLong(14, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteForExam = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM paper_items WHERE examId = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertAll(final List<PaperItem> list,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfPaperItem.insert(list);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateAll(final List<PaperItem> list,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfPaperItem.handleMultiple(list);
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
  public Flow<List<PaperItem>> forExam(final long examId) {
    final String _sql = "SELECT * FROM paper_items WHERE examId = ? ORDER BY setCode, position";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, examId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"paper_items"}, new Callable<List<PaperItem>>() {
      @Override
      @NonNull
      public List<PaperItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfExamId = CursorUtil.getColumnIndexOrThrow(_cursor, "examId");
          final int _cursorIndexOfSetCode = CursorUtil.getColumnIndexOrThrow(_cursor, "setCode");
          final int _cursorIndexOfPosition = CursorUtil.getColumnIndexOrThrow(_cursor, "position");
          final int _cursorIndexOfTopic = CursorUtil.getColumnIndexOrThrow(_cursor, "topic");
          final int _cursorIndexOfDifficulty = CursorUtil.getColumnIndexOrThrow(_cursor, "difficulty");
          final int _cursorIndexOfText = CursorUtil.getColumnIndexOrThrow(_cursor, "text");
          final int _cursorIndexOfOptA = CursorUtil.getColumnIndexOrThrow(_cursor, "optA");
          final int _cursorIndexOfOptB = CursorUtil.getColumnIndexOrThrow(_cursor, "optB");
          final int _cursorIndexOfOptC = CursorUtil.getColumnIndexOrThrow(_cursor, "optC");
          final int _cursorIndexOfOptD = CursorUtil.getColumnIndexOrThrow(_cursor, "optD");
          final int _cursorIndexOfOptE = CursorUtil.getColumnIndexOrThrow(_cursor, "optE");
          final int _cursorIndexOfAnswer = CursorUtil.getColumnIndexOrThrow(_cursor, "answer");
          final List<PaperItem> _result = new ArrayList<PaperItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaperItem _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpExamId;
            _tmpExamId = _cursor.getLong(_cursorIndexOfExamId);
            final String _tmpSetCode;
            _tmpSetCode = _cursor.getString(_cursorIndexOfSetCode);
            final int _tmpPosition;
            _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
            final String _tmpTopic;
            _tmpTopic = _cursor.getString(_cursorIndexOfTopic);
            final String _tmpDifficulty;
            _tmpDifficulty = _cursor.getString(_cursorIndexOfDifficulty);
            final String _tmpText;
            _tmpText = _cursor.getString(_cursorIndexOfText);
            final String _tmpOptA;
            _tmpOptA = _cursor.getString(_cursorIndexOfOptA);
            final String _tmpOptB;
            _tmpOptB = _cursor.getString(_cursorIndexOfOptB);
            final String _tmpOptC;
            _tmpOptC = _cursor.getString(_cursorIndexOfOptC);
            final String _tmpOptD;
            _tmpOptD = _cursor.getString(_cursorIndexOfOptD);
            final String _tmpOptE;
            _tmpOptE = _cursor.getString(_cursorIndexOfOptE);
            final String _tmpAnswer;
            _tmpAnswer = _cursor.getString(_cursorIndexOfAnswer);
            _item = new PaperItem(_tmpId,_tmpExamId,_tmpSetCode,_tmpPosition,_tmpTopic,_tmpDifficulty,_tmpText,_tmpOptA,_tmpOptB,_tmpOptC,_tmpOptD,_tmpOptE,_tmpAnswer);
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
      final Continuation<? super List<PaperItem>> $completion) {
    final String _sql = "SELECT * FROM paper_items WHERE examId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, examId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<PaperItem>>() {
      @Override
      @NonNull
      public List<PaperItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfExamId = CursorUtil.getColumnIndexOrThrow(_cursor, "examId");
          final int _cursorIndexOfSetCode = CursorUtil.getColumnIndexOrThrow(_cursor, "setCode");
          final int _cursorIndexOfPosition = CursorUtil.getColumnIndexOrThrow(_cursor, "position");
          final int _cursorIndexOfTopic = CursorUtil.getColumnIndexOrThrow(_cursor, "topic");
          final int _cursorIndexOfDifficulty = CursorUtil.getColumnIndexOrThrow(_cursor, "difficulty");
          final int _cursorIndexOfText = CursorUtil.getColumnIndexOrThrow(_cursor, "text");
          final int _cursorIndexOfOptA = CursorUtil.getColumnIndexOrThrow(_cursor, "optA");
          final int _cursorIndexOfOptB = CursorUtil.getColumnIndexOrThrow(_cursor, "optB");
          final int _cursorIndexOfOptC = CursorUtil.getColumnIndexOrThrow(_cursor, "optC");
          final int _cursorIndexOfOptD = CursorUtil.getColumnIndexOrThrow(_cursor, "optD");
          final int _cursorIndexOfOptE = CursorUtil.getColumnIndexOrThrow(_cursor, "optE");
          final int _cursorIndexOfAnswer = CursorUtil.getColumnIndexOrThrow(_cursor, "answer");
          final List<PaperItem> _result = new ArrayList<PaperItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PaperItem _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpExamId;
            _tmpExamId = _cursor.getLong(_cursorIndexOfExamId);
            final String _tmpSetCode;
            _tmpSetCode = _cursor.getString(_cursorIndexOfSetCode);
            final int _tmpPosition;
            _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
            final String _tmpTopic;
            _tmpTopic = _cursor.getString(_cursorIndexOfTopic);
            final String _tmpDifficulty;
            _tmpDifficulty = _cursor.getString(_cursorIndexOfDifficulty);
            final String _tmpText;
            _tmpText = _cursor.getString(_cursorIndexOfText);
            final String _tmpOptA;
            _tmpOptA = _cursor.getString(_cursorIndexOfOptA);
            final String _tmpOptB;
            _tmpOptB = _cursor.getString(_cursorIndexOfOptB);
            final String _tmpOptC;
            _tmpOptC = _cursor.getString(_cursorIndexOfOptC);
            final String _tmpOptD;
            _tmpOptD = _cursor.getString(_cursorIndexOfOptD);
            final String _tmpOptE;
            _tmpOptE = _cursor.getString(_cursorIndexOfOptE);
            final String _tmpAnswer;
            _tmpAnswer = _cursor.getString(_cursorIndexOfAnswer);
            _item = new PaperItem(_tmpId,_tmpExamId,_tmpSetCode,_tmpPosition,_tmpTopic,_tmpDifficulty,_tmpText,_tmpOptA,_tmpOptB,_tmpOptC,_tmpOptD,_tmpOptE,_tmpAnswer);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
