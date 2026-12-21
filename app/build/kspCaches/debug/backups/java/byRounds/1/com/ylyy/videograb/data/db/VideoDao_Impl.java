package com.ylyy.videograb.data.db;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.EntityUpsertionAdapter;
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
public final class VideoDao_Impl implements VideoDao {
  private final RoomDatabase __db;

  private final SharedSQLiteStatement __preparedStmtOfSetState;

  private final SharedSQLiteStatement __preparedStmtOfMarkDone;

  private final EntityUpsertionAdapter<VideoEntity> __upsertionAdapterOfVideoEntity;

  public VideoDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__preparedStmtOfSetState = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE videos SET downloadState = ?, progress = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkDone = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE videos SET localPath = ?, sizeBytes = ?, downloadState = 2, progress = 100, savedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__upsertionAdapterOfVideoEntity = new EntityUpsertionAdapter<VideoEntity>(new EntityInsertionAdapter<VideoEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `videos` (`id`,`authorId`,`platform`,`title`,`cover`,`durationMs`,`pageUrl`,`cid`,`pubTime`,`downloadState`,`progress`,`localPath`,`sizeBytes`,`savedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final VideoEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getAuthorId());
        statement.bindString(3, entity.getPlatform());
        statement.bindString(4, entity.getTitle());
        statement.bindString(5, entity.getCover());
        statement.bindLong(6, entity.getDurationMs());
        statement.bindString(7, entity.getPageUrl());
        statement.bindString(8, entity.getCid());
        statement.bindLong(9, entity.getPubTime());
        statement.bindLong(10, entity.getDownloadState());
        statement.bindLong(11, entity.getProgress());
        statement.bindString(12, entity.getLocalPath());
        statement.bindLong(13, entity.getSizeBytes());
        statement.bindLong(14, entity.getSavedAt());
      }
    }, new EntityDeletionOrUpdateAdapter<VideoEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `videos` SET `id` = ?,`authorId` = ?,`platform` = ?,`title` = ?,`cover` = ?,`durationMs` = ?,`pageUrl` = ?,`cid` = ?,`pubTime` = ?,`downloadState` = ?,`progress` = ?,`localPath` = ?,`sizeBytes` = ?,`savedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final VideoEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getAuthorId());
        statement.bindString(3, entity.getPlatform());
        statement.bindString(4, entity.getTitle());
        statement.bindString(5, entity.getCover());
        statement.bindLong(6, entity.getDurationMs());
        statement.bindString(7, entity.getPageUrl());
        statement.bindString(8, entity.getCid());
        statement.bindLong(9, entity.getPubTime());
        statement.bindLong(10, entity.getDownloadState());
        statement.bindLong(11, entity.getProgress());
        statement.bindString(12, entity.getLocalPath());
        statement.bindLong(13, entity.getSizeBytes());
        statement.bindLong(14, entity.getSavedAt());
        statement.bindString(15, entity.getId());
      }
    });
  }

  @Override
  public Object setState(final String id, final int state, final int progress,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetState.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, state);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, progress);
        _argIndex = 3;
        _stmt.bindString(_argIndex, id);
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
          __preparedStmtOfSetState.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markDone(final String id, final String path, final long size, final long time,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkDone.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, path);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, size);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, time);
        _argIndex = 4;
        _stmt.bindString(_argIndex, id);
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
          __preparedStmtOfMarkDone.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsertAll(final List<VideoEntity> videos,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfVideoEntity.upsert(videos);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final VideoEntity video, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfVideoEntity.upsert(video);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<VideoEntity>> observeByAuthor(final String authorId) {
    final String _sql = "SELECT * FROM videos WHERE authorId = ? ORDER BY pubTime DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, authorId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"videos"}, new Callable<List<VideoEntity>>() {
      @Override
      @NonNull
      public List<VideoEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfAuthorId = CursorUtil.getColumnIndexOrThrow(_cursor, "authorId");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCover = CursorUtil.getColumnIndexOrThrow(_cursor, "cover");
          final int _cursorIndexOfDurationMs = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMs");
          final int _cursorIndexOfPageUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "pageUrl");
          final int _cursorIndexOfCid = CursorUtil.getColumnIndexOrThrow(_cursor, "cid");
          final int _cursorIndexOfPubTime = CursorUtil.getColumnIndexOrThrow(_cursor, "pubTime");
          final int _cursorIndexOfDownloadState = CursorUtil.getColumnIndexOrThrow(_cursor, "downloadState");
          final int _cursorIndexOfProgress = CursorUtil.getColumnIndexOrThrow(_cursor, "progress");
          final int _cursorIndexOfLocalPath = CursorUtil.getColumnIndexOrThrow(_cursor, "localPath");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSavedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "savedAt");
          final List<VideoEntity> _result = new ArrayList<VideoEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final VideoEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpAuthorId;
            _tmpAuthorId = _cursor.getString(_cursorIndexOfAuthorId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpCover;
            _tmpCover = _cursor.getString(_cursorIndexOfCover);
            final long _tmpDurationMs;
            _tmpDurationMs = _cursor.getLong(_cursorIndexOfDurationMs);
            final String _tmpPageUrl;
            _tmpPageUrl = _cursor.getString(_cursorIndexOfPageUrl);
            final String _tmpCid;
            _tmpCid = _cursor.getString(_cursorIndexOfCid);
            final long _tmpPubTime;
            _tmpPubTime = _cursor.getLong(_cursorIndexOfPubTime);
            final int _tmpDownloadState;
            _tmpDownloadState = _cursor.getInt(_cursorIndexOfDownloadState);
            final int _tmpProgress;
            _tmpProgress = _cursor.getInt(_cursorIndexOfProgress);
            final String _tmpLocalPath;
            _tmpLocalPath = _cursor.getString(_cursorIndexOfLocalPath);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final long _tmpSavedAt;
            _tmpSavedAt = _cursor.getLong(_cursorIndexOfSavedAt);
            _item = new VideoEntity(_tmpId,_tmpAuthorId,_tmpPlatform,_tmpTitle,_tmpCover,_tmpDurationMs,_tmpPageUrl,_tmpCid,_tmpPubTime,_tmpDownloadState,_tmpProgress,_tmpLocalPath,_tmpSizeBytes,_tmpSavedAt);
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
  public Flow<List<VideoEntity>> observeDownloads() {
    final String _sql = "SELECT * FROM videos WHERE downloadState IN (1, 2, 3) ORDER BY savedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"videos"}, new Callable<List<VideoEntity>>() {
      @Override
      @NonNull
      public List<VideoEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfAuthorId = CursorUtil.getColumnIndexOrThrow(_cursor, "authorId");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCover = CursorUtil.getColumnIndexOrThrow(_cursor, "cover");
          final int _cursorIndexOfDurationMs = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMs");
          final int _cursorIndexOfPageUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "pageUrl");
          final int _cursorIndexOfCid = CursorUtil.getColumnIndexOrThrow(_cursor, "cid");
          final int _cursorIndexOfPubTime = CursorUtil.getColumnIndexOrThrow(_cursor, "pubTime");
          final int _cursorIndexOfDownloadState = CursorUtil.getColumnIndexOrThrow(_cursor, "downloadState");
          final int _cursorIndexOfProgress = CursorUtil.getColumnIndexOrThrow(_cursor, "progress");
          final int _cursorIndexOfLocalPath = CursorUtil.getColumnIndexOrThrow(_cursor, "localPath");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSavedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "savedAt");
          final List<VideoEntity> _result = new ArrayList<VideoEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final VideoEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpAuthorId;
            _tmpAuthorId = _cursor.getString(_cursorIndexOfAuthorId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpCover;
            _tmpCover = _cursor.getString(_cursorIndexOfCover);
            final long _tmpDurationMs;
            _tmpDurationMs = _cursor.getLong(_cursorIndexOfDurationMs);
            final String _tmpPageUrl;
            _tmpPageUrl = _cursor.getString(_cursorIndexOfPageUrl);
            final String _tmpCid;
            _tmpCid = _cursor.getString(_cursorIndexOfCid);
            final long _tmpPubTime;
            _tmpPubTime = _cursor.getLong(_cursorIndexOfPubTime);
            final int _tmpDownloadState;
            _tmpDownloadState = _cursor.getInt(_cursorIndexOfDownloadState);
            final int _tmpProgress;
            _tmpProgress = _cursor.getInt(_cursorIndexOfProgress);
            final String _tmpLocalPath;
            _tmpLocalPath = _cursor.getString(_cursorIndexOfLocalPath);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final long _tmpSavedAt;
            _tmpSavedAt = _cursor.getLong(_cursorIndexOfSavedAt);
            _item = new VideoEntity(_tmpId,_tmpAuthorId,_tmpPlatform,_tmpTitle,_tmpCover,_tmpDurationMs,_tmpPageUrl,_tmpCid,_tmpPubTime,_tmpDownloadState,_tmpProgress,_tmpLocalPath,_tmpSizeBytes,_tmpSavedAt);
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
  public Object get(final String id, final Continuation<? super VideoEntity> $completion) {
    final String _sql = "SELECT * FROM videos WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<VideoEntity>() {
      @Override
      @Nullable
      public VideoEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfAuthorId = CursorUtil.getColumnIndexOrThrow(_cursor, "authorId");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCover = CursorUtil.getColumnIndexOrThrow(_cursor, "cover");
          final int _cursorIndexOfDurationMs = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMs");
          final int _cursorIndexOfPageUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "pageUrl");
          final int _cursorIndexOfCid = CursorUtil.getColumnIndexOrThrow(_cursor, "cid");
          final int _cursorIndexOfPubTime = CursorUtil.getColumnIndexOrThrow(_cursor, "pubTime");
          final int _cursorIndexOfDownloadState = CursorUtil.getColumnIndexOrThrow(_cursor, "downloadState");
          final int _cursorIndexOfProgress = CursorUtil.getColumnIndexOrThrow(_cursor, "progress");
          final int _cursorIndexOfLocalPath = CursorUtil.getColumnIndexOrThrow(_cursor, "localPath");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSavedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "savedAt");
          final VideoEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpAuthorId;
            _tmpAuthorId = _cursor.getString(_cursorIndexOfAuthorId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpCover;
            _tmpCover = _cursor.getString(_cursorIndexOfCover);
            final long _tmpDurationMs;
            _tmpDurationMs = _cursor.getLong(_cursorIndexOfDurationMs);
            final String _tmpPageUrl;
            _tmpPageUrl = _cursor.getString(_cursorIndexOfPageUrl);
            final String _tmpCid;
            _tmpCid = _cursor.getString(_cursorIndexOfCid);
            final long _tmpPubTime;
            _tmpPubTime = _cursor.getLong(_cursorIndexOfPubTime);
            final int _tmpDownloadState;
            _tmpDownloadState = _cursor.getInt(_cursorIndexOfDownloadState);
            final int _tmpProgress;
            _tmpProgress = _cursor.getInt(_cursorIndexOfProgress);
            final String _tmpLocalPath;
            _tmpLocalPath = _cursor.getString(_cursorIndexOfLocalPath);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final long _tmpSavedAt;
            _tmpSavedAt = _cursor.getLong(_cursorIndexOfSavedAt);
            _result = new VideoEntity(_tmpId,_tmpAuthorId,_tmpPlatform,_tmpTitle,_tmpCover,_tmpDurationMs,_tmpPageUrl,_tmpCid,_tmpPubTime,_tmpDownloadState,_tmpProgress,_tmpLocalPath,_tmpSizeBytes,_tmpSavedAt);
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

  @Override
  public Flow<VideoEntity> observe(final String id) {
    final String _sql = "SELECT * FROM videos WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"videos"}, new Callable<VideoEntity>() {
      @Override
      @Nullable
      public VideoEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfAuthorId = CursorUtil.getColumnIndexOrThrow(_cursor, "authorId");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCover = CursorUtil.getColumnIndexOrThrow(_cursor, "cover");
          final int _cursorIndexOfDurationMs = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMs");
          final int _cursorIndexOfPageUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "pageUrl");
          final int _cursorIndexOfCid = CursorUtil.getColumnIndexOrThrow(_cursor, "cid");
          final int _cursorIndexOfPubTime = CursorUtil.getColumnIndexOrThrow(_cursor, "pubTime");
          final int _cursorIndexOfDownloadState = CursorUtil.getColumnIndexOrThrow(_cursor, "downloadState");
          final int _cursorIndexOfProgress = CursorUtil.getColumnIndexOrThrow(_cursor, "progress");
          final int _cursorIndexOfLocalPath = CursorUtil.getColumnIndexOrThrow(_cursor, "localPath");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSavedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "savedAt");
          final VideoEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpAuthorId;
            _tmpAuthorId = _cursor.getString(_cursorIndexOfAuthorId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpCover;
            _tmpCover = _cursor.getString(_cursorIndexOfCover);
            final long _tmpDurationMs;
            _tmpDurationMs = _cursor.getLong(_cursorIndexOfDurationMs);
            final String _tmpPageUrl;
            _tmpPageUrl = _cursor.getString(_cursorIndexOfPageUrl);
            final String _tmpCid;
            _tmpCid = _cursor.getString(_cursorIndexOfCid);
            final long _tmpPubTime;
            _tmpPubTime = _cursor.getLong(_cursorIndexOfPubTime);
            final int _tmpDownloadState;
            _tmpDownloadState = _cursor.getInt(_cursorIndexOfDownloadState);
            final int _tmpProgress;
            _tmpProgress = _cursor.getInt(_cursorIndexOfProgress);
            final String _tmpLocalPath;
            _tmpLocalPath = _cursor.getString(_cursorIndexOfLocalPath);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final long _tmpSavedAt;
            _tmpSavedAt = _cursor.getLong(_cursorIndexOfSavedAt);
            _result = new VideoEntity(_tmpId,_tmpAuthorId,_tmpPlatform,_tmpTitle,_tmpCover,_tmpDurationMs,_tmpPageUrl,_tmpCid,_tmpPubTime,_tmpDownloadState,_tmpProgress,_tmpLocalPath,_tmpSizeBytes,_tmpSavedAt);
          } else {
            _result = null;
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
