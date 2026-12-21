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
public final class AuthorDao_Impl implements AuthorDao {
  private final RoomDatabase __db;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  private final EntityUpsertionAdapter<AuthorEntity> __upsertionAdapterOfAuthorEntity;

  public AuthorDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM authors WHERE id = ?";
        return _query;
      }
    };
    this.__upsertionAdapterOfAuthorEntity = new EntityUpsertionAdapter<AuthorEntity>(new EntityInsertionAdapter<AuthorEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `authors` (`id`,`platform`,`mid`,`name`,`avatar`,`sign`,`updatedAt`) VALUES (?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AuthorEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getPlatform());
        statement.bindString(3, entity.getMid());
        statement.bindString(4, entity.getName());
        statement.bindString(5, entity.getAvatar());
        statement.bindString(6, entity.getSign());
        statement.bindLong(7, entity.getUpdatedAt());
      }
    }, new EntityDeletionOrUpdateAdapter<AuthorEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `authors` SET `id` = ?,`platform` = ?,`mid` = ?,`name` = ?,`avatar` = ?,`sign` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final AuthorEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getPlatform());
        statement.bindString(3, entity.getMid());
        statement.bindString(4, entity.getName());
        statement.bindString(5, entity.getAvatar());
        statement.bindString(6, entity.getSign());
        statement.bindLong(7, entity.getUpdatedAt());
        statement.bindString(8, entity.getId());
      }
    });
  }

  @Override
  public Object delete(final String id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDelete.acquire();
        int _argIndex = 1;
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
          __preparedStmtOfDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object upsert(final AuthorEntity author, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __upsertionAdapterOfAuthorEntity.upsert(author);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<AuthorEntity>> observeAll() {
    final String _sql = "SELECT * FROM authors ORDER BY updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"authors"}, new Callable<List<AuthorEntity>>() {
      @Override
      @NonNull
      public List<AuthorEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfMid = CursorUtil.getColumnIndexOrThrow(_cursor, "mid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfAvatar = CursorUtil.getColumnIndexOrThrow(_cursor, "avatar");
          final int _cursorIndexOfSign = CursorUtil.getColumnIndexOrThrow(_cursor, "sign");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<AuthorEntity> _result = new ArrayList<AuthorEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AuthorEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpMid;
            _tmpMid = _cursor.getString(_cursorIndexOfMid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpAvatar;
            _tmpAvatar = _cursor.getString(_cursorIndexOfAvatar);
            final String _tmpSign;
            _tmpSign = _cursor.getString(_cursorIndexOfSign);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new AuthorEntity(_tmpId,_tmpPlatform,_tmpMid,_tmpName,_tmpAvatar,_tmpSign,_tmpUpdatedAt);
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
  public Flow<List<AuthorEntity>> observeByPlatform(final String platform) {
    final String _sql = "SELECT * FROM authors WHERE platform = ? ORDER BY updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, platform);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"authors"}, new Callable<List<AuthorEntity>>() {
      @Override
      @NonNull
      public List<AuthorEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfMid = CursorUtil.getColumnIndexOrThrow(_cursor, "mid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfAvatar = CursorUtil.getColumnIndexOrThrow(_cursor, "avatar");
          final int _cursorIndexOfSign = CursorUtil.getColumnIndexOrThrow(_cursor, "sign");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<AuthorEntity> _result = new ArrayList<AuthorEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AuthorEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpMid;
            _tmpMid = _cursor.getString(_cursorIndexOfMid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpAvatar;
            _tmpAvatar = _cursor.getString(_cursorIndexOfAvatar);
            final String _tmpSign;
            _tmpSign = _cursor.getString(_cursorIndexOfSign);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new AuthorEntity(_tmpId,_tmpPlatform,_tmpMid,_tmpName,_tmpAvatar,_tmpSign,_tmpUpdatedAt);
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
  public Object get(final String id, final Continuation<? super AuthorEntity> $completion) {
    final String _sql = "SELECT * FROM authors WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<AuthorEntity>() {
      @Override
      @Nullable
      public AuthorEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfPlatform = CursorUtil.getColumnIndexOrThrow(_cursor, "platform");
          final int _cursorIndexOfMid = CursorUtil.getColumnIndexOrThrow(_cursor, "mid");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfAvatar = CursorUtil.getColumnIndexOrThrow(_cursor, "avatar");
          final int _cursorIndexOfSign = CursorUtil.getColumnIndexOrThrow(_cursor, "sign");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final AuthorEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpPlatform;
            _tmpPlatform = _cursor.getString(_cursorIndexOfPlatform);
            final String _tmpMid;
            _tmpMid = _cursor.getString(_cursorIndexOfMid);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpAvatar;
            _tmpAvatar = _cursor.getString(_cursorIndexOfAvatar);
            final String _tmpSign;
            _tmpSign = _cursor.getString(_cursorIndexOfSign);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new AuthorEntity(_tmpId,_tmpPlatform,_tmpMid,_tmpName,_tmpAvatar,_tmpSign,_tmpUpdatedAt);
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
