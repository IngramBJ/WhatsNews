package com.example.whatsnews.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.whatsnews.model.Comment
import com.example.whatsnews.model.Favorite
import com.example.whatsnews.model.Post
import com.example.whatsnews.model.User
import java.util.Date

class UserDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "whatsnews.db"
        private const val DATABASE_VERSION = 8  // 增加版本号

        // 用户表
        private const val TABLE_USERS = "users"
        private const val COLUMN_ID = "id"
        private const val COLUMN_USERNAME = "username"
        private const val COLUMN_EMAIL = "email"
        private const val COLUMN_PASSWORD = "password"
        private const val COLUMN_CREATED_AT = "created_at"
        private const val COLUMN_LAST_LOGIN_AT = "last_login_at"
        private const val COLUMN_GENDER = "gender"
        private const val COLUMN_AVATAR_RES_ID = "avatar_res_id"
        private const val COLUMN_AVATAR_URI = "avatar_uri"
        private const val COLUMN_IS_ADMIN = "is_admin"

        // 收藏表
        private const val TABLE_FAVORITES = "favorites"
        private const val COLUMN_FAV_ID = "id"
        private const val COLUMN_FAV_USER_ID = "user_id"
        private const val COLUMN_FAV_NEWS_TITLE = "news_title"
        private const val COLUMN_FAV_NEWS_LINK = "news_link"
        private const val COLUMN_FAV_NEWS_DESCRIPTION = "news_description"
        private const val COLUMN_FAV_NEWS_SOURCE = "news_source"
        private const val COLUMN_FAV_NEWS_IMAGE_URL = "news_image_url"
        private const val COLUMN_FAV_NEWS_PUB_DATE = "news_pub_date"
        private const val COLUMN_FAV_TIME = "favorite_time"

        // 评论表
        private const val TABLE_COMMENTS = "comments"
        private const val COLUMN_COMMENT_ID = "id"
        private const val COLUMN_COMMENT_USER_ID = "user_id"
        private const val COLUMN_COMMENT_USER_NAME = "user_name"
        private const val COLUMN_COMMENT_NEWS_LINK = "news_link"
        private const val COLUMN_COMMENT_POST_ID = "post_id"
        private const val COLUMN_COMMENT_CONTENT = "content"
        private const val COLUMN_COMMENT_TIME = "comment_time"

        //帖子
        private const val TABLE_POSTS = "posts"
        private const val COLUMN_POST_ID = "id"
        private const val COLUMN_POST_USER_ID = "user_id"
        private const val COLUMN_POST_USER_NAME = "user_name"
        private const val COLUMN_POST_TITLE = "title"
        private const val COLUMN_POST_CONTENT = "content"
        private const val COLUMN_POST_TIME = "post_time"
        private const val COLUMN_POST_VIEW_COUNT = "view_count"
        private const val COLUMN_POST_IMAGE_URI = "image_uri"  // 添加图片
    }

    override fun onCreate(db: SQLiteDatabase) {
        // 创建用户表
        val createUsersTableQuery = """
            CREATE TABLE $TABLE_USERS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_USERNAME TEXT UNIQUE NOT NULL,
                $COLUMN_EMAIL TEXT UNIQUE NOT NULL,
                $COLUMN_PASSWORD TEXT NOT NULL,
                $COLUMN_CREATED_AT INTEGER NOT NULL,
                $COLUMN_GENDER TEXT,
                $COLUMN_LAST_LOGIN_AT INTEGER NOT NULL,
                $COLUMN_AVATAR_RES_ID INTEGER DEFAULT 0,
                $COLUMN_AVATAR_URI TEXT,
                $COLUMN_IS_ADMIN INTEGER DEFAULT 0
            )
        """.trimIndent()
        db.execSQL(createUsersTableQuery)

        // 创建收藏表
        val createFavoritesTableQuery = """
            CREATE TABLE $TABLE_FAVORITES (
                $COLUMN_FAV_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_FAV_USER_ID INTEGER NOT NULL,
                $COLUMN_FAV_NEWS_TITLE TEXT NOT NULL,
                $COLUMN_FAV_NEWS_LINK TEXT NOT NULL,
                $COLUMN_FAV_NEWS_DESCRIPTION TEXT,
                $COLUMN_FAV_NEWS_SOURCE TEXT,
                $COLUMN_FAV_NEWS_IMAGE_URL TEXT,
                $COLUMN_FAV_NEWS_PUB_DATE INTEGER,
                $COLUMN_FAV_TIME INTEGER NOT NULL,
                FOREIGN KEY($COLUMN_FAV_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID),
                UNIQUE($COLUMN_FAV_USER_ID, $COLUMN_FAV_NEWS_LINK)
            )
        """.trimIndent()
        db.execSQL(createFavoritesTableQuery)

        // 创建评论表
        val createCommentsTableQuery = """
            CREATE TABLE $TABLE_COMMENTS (
            $COLUMN_COMMENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COLUMN_COMMENT_USER_ID INTEGER NOT NULL,
            $COLUMN_COMMENT_USER_NAME TEXT NOT NULL,
            $COLUMN_COMMENT_NEWS_LINK TEXT,
            $COLUMN_COMMENT_POST_ID INTEGER DEFAULT 0,
            $COLUMN_COMMENT_CONTENT TEXT NOT NULL,
            $COLUMN_COMMENT_TIME INTEGER NOT NULL,
            FOREIGN KEY($COLUMN_COMMENT_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID)
    )
        """.trimIndent()
        db.execSQL(createCommentsTableQuery)

        val createPostsTableQuery = """
           CREATE TABLE $TABLE_POSTS (
               $COLUMN_POST_ID INTEGER PRIMARY KEY AUTOINCREMENT,
               $COLUMN_POST_USER_ID INTEGER NOT NULL,
               $COLUMN_POST_USER_NAME TEXT NOT NULL,
               $COLUMN_POST_TITLE TEXT NOT NULL,
               $COLUMN_POST_CONTENT TEXT NOT NULL,
               $COLUMN_POST_IMAGE_URI TEXT,
               $COLUMN_POST_TIME INTEGER NOT NULL,
               $COLUMN_POST_VIEW_COUNT INTEGER DEFAULT 0,
               FOREIGN KEY($COLUMN_POST_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID)
            )
        """.trimIndent()
        db.execSQL(createPostsTableQuery)
    }




    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 升级数据库时删除旧表并创建新表
        if (oldVersion < 2) {
            try {
                // 尝试添加性别字段（如果不存在）
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_GENDER TEXT DEFAULT '未设置'")
            } catch (e: Exception) {
                // 列可能已存在，忽略错误
            }
        }

        if (oldVersion < 3) {
            try {
                // 尝试添加头像字段（如果不存在）
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_AVATAR_RES_ID INTEGER DEFAULT 0")
            } catch (e: Exception) {
                // 列可能已存在，忽略错误
            }

            try {
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_AVATAR_URI TEXT")
            } catch (e: Exception) {
                // 列可能已存在，忽略错误
            }
        }

        if (oldVersion < 5) {
            // 创建收藏表
            val createFavoritesTableQuery = """
                CREATE TABLE IF NOT EXISTS $TABLE_FAVORITES (
                    $COLUMN_FAV_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COLUMN_FAV_USER_ID INTEGER NOT NULL,
                    $COLUMN_FAV_NEWS_TITLE TEXT NOT NULL,
                    $COLUMN_FAV_NEWS_LINK TEXT NOT NULL,
                    $COLUMN_FAV_NEWS_DESCRIPTION TEXT,
                    $COLUMN_FAV_NEWS_SOURCE TEXT,
                    $COLUMN_FAV_NEWS_IMAGE_URL TEXT,
                    $COLUMN_FAV_NEWS_PUB_DATE INTEGER,
                    $COLUMN_FAV_TIME INTEGER NOT NULL,
                    FOREIGN KEY($COLUMN_FAV_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID),
                    UNIQUE($COLUMN_FAV_USER_ID, $COLUMN_FAV_NEWS_LINK)
                )
            """.trimIndent()
            db.execSQL(createFavoritesTableQuery)

            // 创建评论表
            val createCommentsTableQuery = """
                CREATE TABLE IF NOT EXISTS $TABLE_COMMENTS (
                    $COLUMN_COMMENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COLUMN_COMMENT_USER_ID INTEGER NOT NULL,
                    $COLUMN_COMMENT_USER_NAME TEXT NOT NULL,
                    $COLUMN_COMMENT_NEWS_LINK TEXT NOT NULL,
                    $COLUMN_COMMENT_CONTENT TEXT NOT NULL,
                    $COLUMN_COMMENT_TIME INTEGER NOT NULL,
                    FOREIGN KEY($COLUMN_COMMENT_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID)
                )
            """.trimIndent()
            db.execSQL(createCommentsTableQuery)
        }

        if (oldVersion < 6) {
            // 创建帖子表
            val createPostsTableQuery = """
                CREATE TABLE IF NOT EXISTS $TABLE_POSTS (
                    $COLUMN_POST_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COLUMN_POST_USER_ID INTEGER NOT NULL,
                    $COLUMN_POST_USER_NAME TEXT NOT NULL,
                    $COLUMN_POST_TITLE TEXT NOT NULL,
                    $COLUMN_POST_CONTENT TEXT NOT NULL,
                    $COLUMN_POST_TIME INTEGER NOT NULL,
                    $COLUMN_POST_VIEW_COUNT INTEGER DEFAULT 0,
                    FOREIGN KEY($COLUMN_POST_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID)
                )
        """.trimIndent()
            db.execSQL(createPostsTableQuery)
        }

        if (oldVersion < 6) {
            try {
                // 添加帖子ID字段到评论表
                db.execSQL("ALTER TABLE $TABLE_COMMENTS ADD COLUMN $COLUMN_COMMENT_POST_ID INTEGER DEFAULT 0")
            } catch (e: Exception) {
                // 列可能已存在，忽略错误
            }
        }

        if (oldVersion < 7) {
            try {
                // 添加管理员字段到用户表
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_IS_ADMIN INTEGER DEFAULT 0")
            } catch (e: Exception) {
                // 列可能已存在，忽略错误
            }
        }

        if (oldVersion < 8) {
            try {
                // 添加图片URI字段到帖子表
                db.execSQL("ALTER TABLE $TABLE_POSTS ADD COLUMN $COLUMN_POST_IMAGE_URI TEXT")
            } catch (e: Exception) {
                // 列可能已存在，忽略错误
            }
        }

    }

    fun updateUserProfileWithoutClosing(db: SQLiteDatabase, userId: Long, username: String, email: String, gender: String): Int {
        val values = ContentValues().apply {
            put(COLUMN_USERNAME, username)
            put(COLUMN_EMAIL, email)
            put(COLUMN_GENDER, gender)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        return db.update(TABLE_USERS, values, selection, selectionArgs)
    }

    fun updateUserPasswordWithoutClosing(db: SQLiteDatabase, userId: Long, newPassword: String): Int {
        val values = ContentValues().apply {
            put(COLUMN_PASSWORD, newPassword)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        return db.update(TABLE_USERS, values, selection, selectionArgs)
    }

    fun updateUserAvatarResIdWithoutClosing(db: SQLiteDatabase, userId: Long, avatarResId: Int): Int {
        val values = ContentValues().apply {
            put(COLUMN_AVATAR_RES_ID, avatarResId)
            // 当设置资源ID时，清除URI
            putNull(COLUMN_AVATAR_URI)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        return db.update(TABLE_USERS, values, selection, selectionArgs)
    }

    fun updateUserAvatarUriWithoutClosing(db: SQLiteDatabase, userId: Long, avatarUri: String): Int {
        val values = ContentValues().apply {
            put(COLUMN_AVATAR_URI, avatarUri)
            // 当设置URI时，清除资源ID
            put(COLUMN_AVATAR_RES_ID, 0)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        return db.update(TABLE_USERS, values, selection, selectionArgs)
    }

    // 添加新用户
    fun addUser(user: User): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_USERNAME, user.username)
            put(COLUMN_EMAIL, user.email)
            put(COLUMN_PASSWORD, user.password)
            put(COLUMN_CREATED_AT, user.createdAt)
            put(COLUMN_LAST_LOGIN_AT, user.lastLoginAt)
            put(COLUMN_GENDER, user.gender ?: "未设置")  // 添加性别
            put(COLUMN_AVATAR_RES_ID, user.avatarResId ?: 0)  // 添加头像资源ID
            put(COLUMN_AVATAR_URI, user.avatarUri)  // 添加头像URI
            put(COLUMN_IS_ADMIN, if (user.isAdmin) 1 else 0)  // 添加管理员标志
        }
        // 插入行并返回主键ID
        val id = db.insert(TABLE_USERS, null, values)
        db.close()
        return id
    }

    fun updateUserAvatarResId(userId: Long, avatarResId: Int): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_AVATAR_RES_ID, avatarResId)
            // 当设置资源ID时，清除URI
            putNull(COLUMN_AVATAR_URI)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val count = db.update(TABLE_USERS, values, selection, selectionArgs)
        db.close()
        return count
    }

    // 更新用户头像URI
    fun updateUserAvatarUri(userId: Long, avatarUri: String): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_AVATAR_URI, avatarUri)
            // 当设置URI时，清除资源ID
            put(COLUMN_AVATAR_RES_ID, 0)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val count = db.update(TABLE_USERS, values, selection, selectionArgs)
        db.close()
        return count
    }

    // 获取用户头像资源ID
    fun getUserAvatarResId(userId: Long): Int {
        val db = this.readableDatabase
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_AVATAR_RES_ID),
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        var avatarResId = 0
        if (cursor.moveToFirst()) {
            avatarResId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_AVATAR_RES_ID))
        }
        cursor.close()
        db.close()
        return avatarResId
    }

    // 获取用户头像URI
    fun getUserAvatarUri(userId: Long): String? {
        val db = this.readableDatabase
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_AVATAR_URI),
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        var avatarUri: String? = null
        if (cursor.moveToFirst()) {
            avatarUri = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AVATAR_URI))
        }
        cursor.close()
        db.close()
        return avatarUri
    }


    // 根据用户名和密码获取用户
    fun getUser(username: String, password: String): User? {
        val db = this.readableDatabase
        val selection = "$COLUMN_USERNAME = ? AND $COLUMN_PASSWORD = ?"
        val selectionArgs = arrayOf(username, password)
        val cursor = db.query(
            TABLE_USERS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        var user: User? = null
        if (cursor.moveToFirst()) {
            val id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID))
            val email = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EMAIL))
            val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT))
            val lastLoginAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_LAST_LOGIN_AT))
            val gender = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GENDER))
            val avatarResId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_AVATAR_RES_ID))
            val avatarUri = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AVATAR_URI))
            val isAdmin = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_ADMIN)) == 1

            user = User(id, username, email, password, createdAt, lastLoginAt, gender, avatarResId, avatarUri, isAdmin)
        }
        cursor.close()
        db.close()
        return user
    }

    // 检查用户名是否已存在
    fun isUsernameExists(username: String): Boolean {
        val db = this.readableDatabase
        val selection = "$COLUMN_USERNAME = ?"
        val selectionArgs = arrayOf(username)
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_ID),
            selection,
            selectionArgs,
            null,
            null,
            null
        )
        val exists = cursor.count > 0
        cursor.close()
        db.close()
        return exists
    }

    // 检查邮箱是否已存在
    fun isEmailExists(email: String): Boolean {
        val db = this.readableDatabase
        val selection = "$COLUMN_EMAIL = ?"
        val selectionArgs = arrayOf(email)
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_ID),
            selection,
            selectionArgs,
            null,
            null,
            null
        )
        val exists = cursor.count > 0
        cursor.close()
        db.close()
        return exists
    }

    // 更新用户最后登录时间
    fun updateLastLoginTime(userId: Long, lastLoginTime: Long): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_LAST_LOGIN_AT, lastLoginTime)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val count = db.update(TABLE_USERS, values, selection, selectionArgs)
        db.close()
        return count
    }

    fun updateUserProfile(userId: Long, username: String, email: String, gender: String): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_USERNAME, username)
            put(COLUMN_EMAIL, email)
            put(COLUMN_GENDER, gender)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val count = db.update(TABLE_USERS, values, selection, selectionArgs)
        db.close()
        return count
    }

    fun verifyUserPassword(userId: Long, password: String): Boolean {
        val db = this.readableDatabase
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_PASSWORD),
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        var isCorrect = false
        if (cursor.moveToFirst()) {
            val storedPassword = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PASSWORD))
            isCorrect = password == storedPassword
        }

        cursor.close()
        db.close()
        return isCorrect
    }

    fun updateUserPassword(userId: Long, newPassword: String): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_PASSWORD, newPassword)
        }
        val selection = "$COLUMN_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val count = db.update(TABLE_USERS, values, selection, selectionArgs)
        db.close()
        return count
    }

    // 收藏相关方法
    fun addFavorite(favorite: Favorite): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_FAV_USER_ID, favorite.userId)
            put(COLUMN_FAV_NEWS_TITLE, favorite.newsTitle)
            put(COLUMN_FAV_NEWS_LINK, favorite.newsLink)
            put(COLUMN_FAV_NEWS_DESCRIPTION, favorite.newsDescription)
            put(COLUMN_FAV_NEWS_SOURCE, favorite.newsSource)
            put(COLUMN_FAV_NEWS_IMAGE_URL, favorite.newsImageUrl)
            put(COLUMN_FAV_NEWS_PUB_DATE, favorite.newsPubDate?.time)
            put(COLUMN_FAV_TIME, favorite.favoriteTime.time)
        }
        val id = db.insert(TABLE_FAVORITES, null, values)
        db.close()
        return id
    }

    fun removeFavorite(userId: Long, newsLink: String): Int {
        val db = this.writableDatabase
        val selection = "$COLUMN_FAV_USER_ID = ? AND $COLUMN_FAV_NEWS_LINK = ?"
        val selectionArgs = arrayOf(userId.toString(), newsLink)
        val count = db.delete(TABLE_FAVORITES, selection, selectionArgs)
        db.close()
        return count
    }

    fun isFavorite(userId: Long, newsLink: String): Boolean {
        val db = this.readableDatabase
        val selection = "$COLUMN_FAV_USER_ID = ? AND $COLUMN_FAV_NEWS_LINK = ?"
        val selectionArgs = arrayOf(userId.toString(), newsLink)
        val cursor = db.query(
            TABLE_FAVORITES,
            arrayOf(COLUMN_FAV_ID),
            selection,
            selectionArgs,
            null,
            null,
            null
        )
        val exists = cursor.count > 0
        cursor.close()
        db.close()
        return exists
    }

    fun getUserFavorites(userId: Long): List<Favorite> {
        val favorites = mutableListOf<Favorite>()
        val db = this.readableDatabase
        val selection = "$COLUMN_FAV_USER_ID = ?"
        val selectionArgs = arrayOf(userId.toString())
        val cursor = db.query(
            TABLE_FAVORITES,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COLUMN_FAV_TIME DESC"
        )

        if (cursor.moveToFirst()) {
            do {
                val favorite = Favorite(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_FAV_ID)),
                    userId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_FAV_USER_ID)),
                    newsTitle = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FAV_NEWS_TITLE)),
                    newsLink = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FAV_NEWS_LINK)),
                    newsDescription = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FAV_NEWS_DESCRIPTION)) ?: "",
                    newsSource = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FAV_NEWS_SOURCE)) ?: "",
                    newsImageUrl = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FAV_NEWS_IMAGE_URL)),
                    newsPubDate = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_FAV_NEWS_PUB_DATE)).let {
                        if (it > 0) Date(it) else null
                    },
                    favoriteTime = Date(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_FAV_TIME)))
                )
                favorites.add(favorite)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return favorites
    }

    // 评论相关方法
    fun addComment(comment: Comment): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_COMMENT_USER_ID, comment.userId)
            put(COLUMN_COMMENT_USER_NAME, comment.userName)
            put(COLUMN_COMMENT_NEWS_LINK, comment.newsLink)
            put(COLUMN_COMMENT_CONTENT, comment.content)
            put(COLUMN_COMMENT_TIME, comment.commentTime.time)
        }
        val id = db.insert(TABLE_COMMENTS, null, values)
        db.close()
        return id
    }

    fun getNewsComments(newsLink: String): List<Comment> {
        val comments = mutableListOf<Comment>()
        val db = this.readableDatabase
        val selection = "$COLUMN_COMMENT_NEWS_LINK = ?"
        val selectionArgs = arrayOf(newsLink)
        val cursor = db.query(
            TABLE_COMMENTS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COLUMN_COMMENT_TIME DESC"
        )

        if (cursor.moveToFirst()) {
            do {
                val comment = Comment(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_ID)),
                    userId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_USER_ID)),
                    userName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_USER_NAME)),
                    newsLink = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_NEWS_LINK)),
                    content = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_CONTENT)),
                    commentTime = Date(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_TIME)))
                )
                comments.add(comment)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return comments
    }

    fun getCommentCount(newsLink: String): Int {
        val db = this.readableDatabase
        val selection = "$COLUMN_COMMENT_NEWS_LINK = ?"
        val selectionArgs = arrayOf(newsLink)
        val cursor = db.query(
            TABLE_COMMENTS,
            arrayOf("COUNT(*) as count"),
            selection,
            selectionArgs,
            null,
            null,
            null
        )
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        db.close()
        return count
    }

    fun addPost(post: Post): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_POST_USER_ID, post.userId)
            put(COLUMN_POST_USER_NAME, post.userName)
            put(COLUMN_POST_TITLE, post.title)
            put(COLUMN_POST_CONTENT, post.content)
            put(COLUMN_POST_IMAGE_URI, post.imageUri)
            put(COLUMN_POST_TIME, post.postTime.time)
            put(COLUMN_POST_VIEW_COUNT, 0)
        }
        val id = db.insert(TABLE_POSTS, null, values)
        //db.close()
        return id
    }

    fun getAllPosts(): List<Post> {
        val posts = mutableListOf<Post>()
        val db = this.readableDatabase
        val cursor = db.query(
            TABLE_POSTS,
            null,
            null,
            null,
            null,
            null,
            "$COLUMN_POST_TIME DESC"
        )

        if (cursor.moveToFirst()) {
            do {
                val post = Post(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_ID)),
                    userId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_USER_ID)),
                    userName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_USER_NAME)),
                    title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_TITLE)),
                    content = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_CONTENT)),
                    imageUri = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_IMAGE_URI)),
                    postTime = Date(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_TIME))),
                    viewCount = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_POST_VIEW_COUNT)),
                    commentCount = getCommentCountForPost(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_ID)))
                )
                posts.add(post)
            } while (cursor.moveToNext())
        }
        cursor.close()
        //db.close()
        return posts
    }

    fun getPost(postId: Long): Post? {
        val db = this.readableDatabase
        val selection = "$COLUMN_POST_ID = ?"
        val selectionArgs = arrayOf(postId.toString())
        val cursor = db.query(
            TABLE_POSTS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            null
        )

        var post: Post? = null
        if (cursor.moveToFirst()) {
            post = Post(
                id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_ID)),
                userId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_USER_ID)),
                userName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_USER_NAME)),
                title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_TITLE)),
                content = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_CONTENT)),
                imageUri = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_POST_IMAGE_URI)),
                postTime = Date(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_TIME))),
                viewCount = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_POST_VIEW_COUNT)),
                commentCount = getCommentCountForPost(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_ID)))
            )

            // 增加浏览次数
            incrementViewCount(postId)
        }
        cursor.close()
        // db.close()
        return post
    }

    private fun incrementViewCount(postId: Long) {
        val db = this.writableDatabase
        db.execSQL("UPDATE $TABLE_POSTS SET $COLUMN_POST_VIEW_COUNT = $COLUMN_POST_VIEW_COUNT + 1 WHERE $COLUMN_POST_ID = ?",
            arrayOf(postId.toString()))
        //db.close()
    }

    fun getCommentCountForPost(postId: Long): Int {
        val db = this.readableDatabase
        val selection = "$COLUMN_COMMENT_POST_ID = ?"
        val selectionArgs = arrayOf(postId.toString())
        val cursor = db.query(
            TABLE_COMMENTS,
            arrayOf("COUNT(*) as count"),
            selection,
            selectionArgs,
            null,
            null,
            null
        )
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        //db.close()
        return count
    }

    fun addPostComment(comment: Comment): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_COMMENT_USER_ID, comment.userId)
            put(COLUMN_COMMENT_USER_NAME, comment.userName)
            put(COLUMN_COMMENT_POST_ID, comment.postId)
            put(COLUMN_COMMENT_CONTENT, comment.content)
            put(COLUMN_COMMENT_TIME, comment.commentTime.time)
            put(COLUMN_COMMENT_NEWS_LINK, "")
        }
        val id = db.insert(TABLE_COMMENTS, null, values)
        //db.close()
        return id
    }

    fun getPostComments(postId: Long): List<Comment> {
        val comments = mutableListOf<Comment>()
        val db = this.readableDatabase
        val selection = "$COLUMN_COMMENT_POST_ID = ?"
        val selectionArgs = arrayOf(postId.toString())
        val cursor = db.query(
            TABLE_COMMENTS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COLUMN_COMMENT_TIME DESC"
        )

        if (cursor.moveToFirst()) {
            do {
                val comment = Comment(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_ID)),
                    userId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_USER_ID)),
                    userName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_USER_NAME)),
                    postId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_POST_ID)),
                    content = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_CONTENT)),
                    commentTime = Date(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMMENT_TIME)))
                )
                comments.add(comment)
            } while (cursor.moveToNext())
        }
        cursor.close()
        //db.close()
        return comments
    }

        // 设置用户为管理员
        fun setUserAsAdmin(username: String, isAdmin: Boolean = true): Int {
            val db = this.writableDatabase
            val values = ContentValues().apply {
                put(COLUMN_IS_ADMIN, if (isAdmin) 1 else 0)
            }
            val selection = "$COLUMN_USERNAME = ?"
            val selectionArgs = arrayOf(username)
            val count = db.update(TABLE_USERS, values, selection, selectionArgs)
            //db.close()
            return count
        }

        // 检查用户是否为管理员
        fun isUserAdmin(userId: Long): Boolean {
            val db = this.readableDatabase
            val selection = "$COLUMN_ID = ?"
            val selectionArgs = arrayOf(userId.toString())
            val cursor = db.query(
                TABLE_USERS,
                arrayOf(COLUMN_IS_ADMIN),
                selection,
                selectionArgs,
                null,
                null,
                null
            )

            var isAdmin = false
            if (cursor.moveToFirst()) {
                isAdmin = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_ADMIN)) == 1
            }
            cursor.close()
            //db.close()
            return isAdmin
        }

    // 删除帖子及其相关评论
    fun deletePost(postId: Long): Boolean {
        val db = this.writableDatabase
        db.beginTransaction()
        try {
            // 先删除帖子相关的评论
            db.delete(TABLE_COMMENTS, "$COLUMN_COMMENT_POST_ID = ?", arrayOf(postId.toString()))

            // 再删除帖子
            val deletedRows = db.delete(TABLE_POSTS, "$COLUMN_POST_ID = ?", arrayOf(postId.toString()))

            db.setTransactionSuccessful()
            return deletedRows > 0
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        } finally {
            db.endTransaction()
            //db.close()
        }
    }

    // 检查用户是否有权限删除帖子
    fun canDeletePost(userId: Long, postId: Long): Boolean {
        // 检查用户是否是管理员
        if (isUserAdmin(userId)) {
            return true
        }

        // 检查帖子是否属于该用户
        val db = this.readableDatabase
        val cursor = db.query(
            TABLE_POSTS,
            arrayOf(COLUMN_POST_USER_ID),
            "$COLUMN_POST_ID = ?",
            arrayOf(postId.toString()),
            null,
            null,
            null
        )

        var isOwner = false
        if (cursor.moveToFirst()) {
            val postUserId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_POST_USER_ID))
            isOwner = (postUserId == userId)
        }

        cursor.close()
        //db.close()
        return isOwner
    }


}