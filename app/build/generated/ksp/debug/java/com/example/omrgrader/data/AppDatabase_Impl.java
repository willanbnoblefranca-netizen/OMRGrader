package com.example.omrgrader.data;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile StudentDao _studentDao;

  private volatile ExamDao _examDao;

  private volatile KeyDao _keyDao;

  private volatile ResultDao _resultDao;

  private volatile QuestionDao _questionDao;

  private volatile TosDao _tosDao;

  private volatile PaperDao _paperDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(3) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `students` (`studentId` TEXT NOT NULL, `code` TEXT NOT NULL, `name` TEXT NOT NULL, `section` TEXT NOT NULL, `className` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`studentId`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `exams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `yearLevel` INTEGER NOT NULL, `section` TEXT NOT NULL, `subject` TEXT NOT NULL, `configJson` TEXT NOT NULL, `passPercent` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `answer_keys` (`examId` INTEGER NOT NULL, `setCode` TEXT NOT NULL, `answers` TEXT NOT NULL, PRIMARY KEY(`examId`, `setCode`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `results` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `examId` INTEGER NOT NULL, `studentId` TEXT NOT NULL, `studentName` TEXT NOT NULL, `section` TEXT NOT NULL, `setCode` TEXT NOT NULL, `answers` TEXT NOT NULL, `score` INTEGER NOT NULL, `total` INTEGER NOT NULL, `scannedAt` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_results_examId_studentId` ON `results` (`examId`, `studentId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `questions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subject` TEXT NOT NULL, `topic` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `text` TEXT NOT NULL, `optA` TEXT NOT NULL, `optB` TEXT NOT NULL, `optC` TEXT NOT NULL, `optD` TEXT NOT NULL, `optE` TEXT NOT NULL, `answer` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `tos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `subject` TEXT NOT NULL, `totalItems` INTEGER NOT NULL, `easyPct` INTEGER NOT NULL, `modPct` INTEGER NOT NULL, `hardPct` INTEGER NOT NULL, `rowsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `paper_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `examId` INTEGER NOT NULL, `setCode` TEXT NOT NULL, `position` INTEGER NOT NULL, `topic` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `text` TEXT NOT NULL, `optA` TEXT NOT NULL, `optB` TEXT NOT NULL, `optC` TEXT NOT NULL, `optD` TEXT NOT NULL, `optE` TEXT NOT NULL, `answer` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'fc4846ddfb4d033d4d807febadb1752c')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `students`");
        db.execSQL("DROP TABLE IF EXISTS `exams`");
        db.execSQL("DROP TABLE IF EXISTS `answer_keys`");
        db.execSQL("DROP TABLE IF EXISTS `results`");
        db.execSQL("DROP TABLE IF EXISTS `questions`");
        db.execSQL("DROP TABLE IF EXISTS `tos`");
        db.execSQL("DROP TABLE IF EXISTS `paper_items`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsStudents = new HashMap<String, TableInfo.Column>(5);
        _columnsStudents.put("studentId", new TableInfo.Column("studentId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStudents.put("code", new TableInfo.Column("code", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStudents.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStudents.put("section", new TableInfo.Column("section", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsStudents.put("className", new TableInfo.Column("className", "TEXT", true, 0, "''", TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysStudents = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesStudents = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoStudents = new TableInfo("students", _columnsStudents, _foreignKeysStudents, _indicesStudents);
        final TableInfo _existingStudents = TableInfo.read(db, "students");
        if (!_infoStudents.equals(_existingStudents)) {
          return new RoomOpenHelper.ValidationResult(false, "students(com.example.omrgrader.data.Student).\n"
                  + " Expected:\n" + _infoStudents + "\n"
                  + " Found:\n" + _existingStudents);
        }
        final HashMap<String, TableInfo.Column> _columnsExams = new HashMap<String, TableInfo.Column>(8);
        _columnsExams.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("yearLevel", new TableInfo.Column("yearLevel", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("section", new TableInfo.Column("section", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("subject", new TableInfo.Column("subject", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("configJson", new TableInfo.Column("configJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("passPercent", new TableInfo.Column("passPercent", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsExams.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysExams = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesExams = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoExams = new TableInfo("exams", _columnsExams, _foreignKeysExams, _indicesExams);
        final TableInfo _existingExams = TableInfo.read(db, "exams");
        if (!_infoExams.equals(_existingExams)) {
          return new RoomOpenHelper.ValidationResult(false, "exams(com.example.omrgrader.data.Exam).\n"
                  + " Expected:\n" + _infoExams + "\n"
                  + " Found:\n" + _existingExams);
        }
        final HashMap<String, TableInfo.Column> _columnsAnswerKeys = new HashMap<String, TableInfo.Column>(3);
        _columnsAnswerKeys.put("examId", new TableInfo.Column("examId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAnswerKeys.put("setCode", new TableInfo.Column("setCode", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAnswerKeys.put("answers", new TableInfo.Column("answers", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysAnswerKeys = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesAnswerKeys = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoAnswerKeys = new TableInfo("answer_keys", _columnsAnswerKeys, _foreignKeysAnswerKeys, _indicesAnswerKeys);
        final TableInfo _existingAnswerKeys = TableInfo.read(db, "answer_keys");
        if (!_infoAnswerKeys.equals(_existingAnswerKeys)) {
          return new RoomOpenHelper.ValidationResult(false, "answer_keys(com.example.omrgrader.data.AnswerKey).\n"
                  + " Expected:\n" + _infoAnswerKeys + "\n"
                  + " Found:\n" + _existingAnswerKeys);
        }
        final HashMap<String, TableInfo.Column> _columnsResults = new HashMap<String, TableInfo.Column>(10);
        _columnsResults.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("examId", new TableInfo.Column("examId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("studentId", new TableInfo.Column("studentId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("studentName", new TableInfo.Column("studentName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("section", new TableInfo.Column("section", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("setCode", new TableInfo.Column("setCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("answers", new TableInfo.Column("answers", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("score", new TableInfo.Column("score", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("total", new TableInfo.Column("total", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsResults.put("scannedAt", new TableInfo.Column("scannedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysResults = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesResults = new HashSet<TableInfo.Index>(1);
        _indicesResults.add(new TableInfo.Index("index_results_examId_studentId", true, Arrays.asList("examId", "studentId"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoResults = new TableInfo("results", _columnsResults, _foreignKeysResults, _indicesResults);
        final TableInfo _existingResults = TableInfo.read(db, "results");
        if (!_infoResults.equals(_existingResults)) {
          return new RoomOpenHelper.ValidationResult(false, "results(com.example.omrgrader.data.ScanRecord).\n"
                  + " Expected:\n" + _infoResults + "\n"
                  + " Found:\n" + _existingResults);
        }
        final HashMap<String, TableInfo.Column> _columnsQuestions = new HashMap<String, TableInfo.Column>(11);
        _columnsQuestions.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("subject", new TableInfo.Column("subject", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("topic", new TableInfo.Column("topic", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("difficulty", new TableInfo.Column("difficulty", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("text", new TableInfo.Column("text", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("optA", new TableInfo.Column("optA", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("optB", new TableInfo.Column("optB", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("optC", new TableInfo.Column("optC", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("optD", new TableInfo.Column("optD", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("optE", new TableInfo.Column("optE", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsQuestions.put("answer", new TableInfo.Column("answer", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysQuestions = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesQuestions = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoQuestions = new TableInfo("questions", _columnsQuestions, _foreignKeysQuestions, _indicesQuestions);
        final TableInfo _existingQuestions = TableInfo.read(db, "questions");
        if (!_infoQuestions.equals(_existingQuestions)) {
          return new RoomOpenHelper.ValidationResult(false, "questions(com.example.omrgrader.data.Question).\n"
                  + " Expected:\n" + _infoQuestions + "\n"
                  + " Found:\n" + _existingQuestions);
        }
        final HashMap<String, TableInfo.Column> _columnsTos = new HashMap<String, TableInfo.Column>(9);
        _columnsTos.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("subject", new TableInfo.Column("subject", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("totalItems", new TableInfo.Column("totalItems", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("easyPct", new TableInfo.Column("easyPct", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("modPct", new TableInfo.Column("modPct", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("hardPct", new TableInfo.Column("hardPct", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("rowsJson", new TableInfo.Column("rowsJson", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTos.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTos = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTos = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoTos = new TableInfo("tos", _columnsTos, _foreignKeysTos, _indicesTos);
        final TableInfo _existingTos = TableInfo.read(db, "tos");
        if (!_infoTos.equals(_existingTos)) {
          return new RoomOpenHelper.ValidationResult(false, "tos(com.example.omrgrader.data.Tos).\n"
                  + " Expected:\n" + _infoTos + "\n"
                  + " Found:\n" + _existingTos);
        }
        final HashMap<String, TableInfo.Column> _columnsPaperItems = new HashMap<String, TableInfo.Column>(13);
        _columnsPaperItems.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("examId", new TableInfo.Column("examId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("setCode", new TableInfo.Column("setCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("position", new TableInfo.Column("position", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("topic", new TableInfo.Column("topic", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("difficulty", new TableInfo.Column("difficulty", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("text", new TableInfo.Column("text", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("optA", new TableInfo.Column("optA", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("optB", new TableInfo.Column("optB", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("optC", new TableInfo.Column("optC", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("optD", new TableInfo.Column("optD", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("optE", new TableInfo.Column("optE", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPaperItems.put("answer", new TableInfo.Column("answer", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysPaperItems = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesPaperItems = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoPaperItems = new TableInfo("paper_items", _columnsPaperItems, _foreignKeysPaperItems, _indicesPaperItems);
        final TableInfo _existingPaperItems = TableInfo.read(db, "paper_items");
        if (!_infoPaperItems.equals(_existingPaperItems)) {
          return new RoomOpenHelper.ValidationResult(false, "paper_items(com.example.omrgrader.data.PaperItem).\n"
                  + " Expected:\n" + _infoPaperItems + "\n"
                  + " Found:\n" + _existingPaperItems);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "fc4846ddfb4d033d4d807febadb1752c", "bccfcba80f1e4f939ab7a58825247d09");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "students","exams","answer_keys","results","questions","tos","paper_items");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `students`");
      _db.execSQL("DELETE FROM `exams`");
      _db.execSQL("DELETE FROM `answer_keys`");
      _db.execSQL("DELETE FROM `results`");
      _db.execSQL("DELETE FROM `questions`");
      _db.execSQL("DELETE FROM `tos`");
      _db.execSQL("DELETE FROM `paper_items`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(StudentDao.class, StudentDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ExamDao.class, ExamDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(KeyDao.class, KeyDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ResultDao.class, ResultDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(QuestionDao.class, QuestionDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TosDao.class, TosDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(PaperDao.class, PaperDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public StudentDao students() {
    if (_studentDao != null) {
      return _studentDao;
    } else {
      synchronized(this) {
        if(_studentDao == null) {
          _studentDao = new StudentDao_Impl(this);
        }
        return _studentDao;
      }
    }
  }

  @Override
  public ExamDao exams() {
    if (_examDao != null) {
      return _examDao;
    } else {
      synchronized(this) {
        if(_examDao == null) {
          _examDao = new ExamDao_Impl(this);
        }
        return _examDao;
      }
    }
  }

  @Override
  public KeyDao keys() {
    if (_keyDao != null) {
      return _keyDao;
    } else {
      synchronized(this) {
        if(_keyDao == null) {
          _keyDao = new KeyDao_Impl(this);
        }
        return _keyDao;
      }
    }
  }

  @Override
  public ResultDao results() {
    if (_resultDao != null) {
      return _resultDao;
    } else {
      synchronized(this) {
        if(_resultDao == null) {
          _resultDao = new ResultDao_Impl(this);
        }
        return _resultDao;
      }
    }
  }

  @Override
  public QuestionDao questions() {
    if (_questionDao != null) {
      return _questionDao;
    } else {
      synchronized(this) {
        if(_questionDao == null) {
          _questionDao = new QuestionDao_Impl(this);
        }
        return _questionDao;
      }
    }
  }

  @Override
  public TosDao tos() {
    if (_tosDao != null) {
      return _tosDao;
    } else {
      synchronized(this) {
        if(_tosDao == null) {
          _tosDao = new TosDao_Impl(this);
        }
        return _tosDao;
      }
    }
  }

  @Override
  public PaperDao paper() {
    if (_paperDao != null) {
      return _paperDao;
    } else {
      synchronized(this) {
        if(_paperDao == null) {
          _paperDao = new PaperDao_Impl(this);
        }
        return _paperDao;
      }
    }
  }
}
