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
public final class QuestionDao_Impl implements QuestionDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<Question> __insertionAdapterOfQuestion;

  private final EntityInsertionAdapter<Question> __insertionAdapterOfQuestion_1;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  public QuestionDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfQuestion = new EntityInsertionAdapter<Question>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `questions` (`id`,`subject`,`topic`,`difficulty`,`text`,`optA`,`optB`,`optC`,`optD`,`optE`,`answer`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Question entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getSubject());
        statement.bindString(3, entity.getTopic());
        statement.bindString(4, entity.getDifficulty());
        statement.bindString(5, entity.getText());
        statement.bindString(6, entity.getOptA());
        statement.bindString(7, entity.getOptB());
        statement.bindString(8, entity.getOptC());
        statement.bindString(9, entity.getOptD());
        statement.bindString(10, entity.getOptE());
        statement.bindString(11, entity.getAnswer());
      }
    };
    this.__insertionAdapterOfQuestion_1 = new EntityInsertionAdapter<Question>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `questions` (`id`,`subject`,`topic`,`difficulty`,`text`,`optA`,`optB`,`optC`,`optD`,`optE`,`answer`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Question entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getSubject());
        statement.bindString(3, entity.getTopic());
        statement.bindString(4, entity.getDifficulty());
        statement.bindString(5, entity.getText());
        statement.bindString(6, entity.getOptA());
        statement.bindString(7, entity.getOptB());
        statement.bindString(8, entity.getOptC());
        statement.bindString(9, entity.getOptD());
        statement.bindString(10, entity.getOptE());
        statement.bindString(11, entity.getAnswer());
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM questions WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object upsert(final Question q, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfQuestion.insertAndReturnId(q);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<Question> list, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfQuestion_1.insert(list);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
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
  public Flow<List<Question>> all() {
    final String _sql = "SELECT * FROM questions ORDER BY subject, topic, difficulty, id";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"questions"}, new Callable<List<Question>>() {
      @Override
      @NonNull
      public List<Question> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfTopic = CursorUtil.getColumnIndexOrThrow(_cursor, "topic");
          final int _cursorIndexOfDifficulty = CursorUtil.getColumnIndexOrThrow(_cursor, "difficulty");
          final int _cursorIndexOfText = CursorUtil.getColumnIndexOrThrow(_cursor, "text");
          final int _cursorIndexOfOptA = CursorUtil.getColumnIndexOrThrow(_cursor, "optA");
          final int _cursorIndexOfOptB = CursorUtil.getColumnIndexOrThrow(_cursor, "optB");
          final int _cursorIndexOfOptC = CursorUtil.getColumnIndexOrThrow(_cursor, "optC");
          final int _cursorIndexOfOptD = CursorUtil.getColumnIndexOrThrow(_cursor, "optD");
          final int _cursorIndexOfOptE = CursorUtil.getColumnIndexOrThrow(_cursor, "optE");
          final int _cursorIndexOfAnswer = CursorUtil.getColumnIndexOrThrow(_cursor, "answer");
          final List<Question> _result = new ArrayList<Question>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Question _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpSubject;
            _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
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
            _item = new Question(_tmpId,_tmpSubject,_tmpTopic,_tmpDifficulty,_tmpText,_tmpOptA,_tmpOptB,_tmpOptC,_tmpOptD,_tmpOptE,_tmpAnswer);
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
  public Object find(final long id, final Continuation<? super Question> $completion) {
    final String _sql = "SELECT * FROM questions WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Question>() {
      @Override
      @Nullable
      public Question call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfSubject = CursorUtil.getColumnIndexOrThrow(_cursor, "subject");
          final int _cursorIndexOfTopic = CursorUtil.getColumnIndexOrThrow(_cursor, "topic");
          final int _cursorIndexOfDifficulty = CursorUtil.getColumnIndexOrThrow(_cursor, "difficulty");
          final int _cursorIndexOfText = CursorUtil.getColumnIndexOrThrow(_cursor, "text");
          final int _cursorIndexOfOptA = CursorUtil.getColumnIndexOrThrow(_cursor, "optA");
          final int _cursorIndexOfOptB = CursorUtil.getColumnIndexOrThrow(_cursor, "optB");
          final int _cursorIndexOfOptC = CursorUtil.getColumnIndexOrThrow(_cursor, "optC");
          final int _cursorIndexOfOptD = CursorUtil.getColumnIndexOrThrow(_cursor, "optD");
          final int _cursorIndexOfOptE = CursorUtil.getColumnIndexOrThrow(_cursor, "optE");
          final int _cursorIndexOfAnswer = CursorUtil.getColumnIndexOrThrow(_cursor, "answer");
          final Question _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpSubject;
            _tmpSubject = _cursor.getString(_cursorIndexOfSubject);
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
            _result = new Question(_tmpId,_tmpSubject,_tmpTopic,_tmpDifficulty,_tmpText,_tmpOptA,_tmpOptB,_tmpOptC,_tmpOptD,_tmpOptE,_tmpAnswer);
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
