[JP] DraslAgent 使用説明書
DraslAgentは、Minecraftの起動引数を動的に書き換え、外部認証サーバーとの
自動ログインを可能にするJavaエージェントです。

■ 基本的な使用方法
実行時に以下のJVM引数を追加してください。
-javaagent:DraslAgent-all.jar

■ システムプロパティ設定 (-Dプロパティ名=値)

認証エンドポイント (自動認証に必要)
myauth.url.auth    : 認証用URL
(例: https://example.com/authlib-injector/authserver/authenticate)
myauth.url.signout : サインアウト用URL
(例: https://example.com/authlib-injector/authserver/signout)

ユーザー認証情報
myauth.user : ユーザー名またはメールアドレス
myauth.pass : パスワード
※URLとこれらを指定すると、起動時に自動的に認証リクエストを送信します。

強制上書きオプション（指定した場合、認証結果より優先されます）
myauth.token : アクセストークンを直接指定（指定時は自動認証をスキップ）
myauth.uuid  : UUIDを直接指定
myauth.userType : ユーザータイプを指定（デフォルト: mojang）

動作設定
myauth.autosignout : 認証前に他セッションをログアウトさせるか (true/false)
※多重起動を行う場合は false に設定してください。

■ 優先順位の仕組み
・プロパティ(token/uuid)を指定した場合、その値で強制的に上書きします。
・指定しない場合は、認証サーバーから取得した値を自動的に使用します。
・どちらも指定・取得できなかった項目は、元の引数を維持します。

[EN] DraslAgent Usage Guide
DraslAgent is a Java agent that dynamically overwrites Minecraft launch
arguments to enable automatic login with external authentication servers.

■ Basic Usage
Add the following JVM argument at runtime:
-javaagent:DraslAgent-all.jar

■ System Properties (-Dproperty.name=value)

Authentication Endpoints (Required for auto-auth)
myauth.url.auth    : Authentication URL
(e.g., https://example.com/authlib-injector/authserver/authenticate)
myauth.url.signout : Sign-out URL
(e.g., https://example.com/authlib-injector/authserver/signout)

Credentials
myauth.user : Username or Email address
myauth.pass : Password

If both URLs and credentials are set, an auth request is sent automatically.

Forced Override (Takes priority over auth results)
myauth.token : Manually specify Access Token (Skips auth if set)
myauth.uuid  : Manually specify Player UUID
myauth.userType : Specify User Type (Default: mojang)

Behavior Settings
myauth.autosignout : Sign out other sessions before auth (true/false)

Set to "false" for multiple instances of the same account.

■ How Priority Works

If token/uuid properties are provided, they will forcibly overwrite arguments.

If not provided, values obtained from the auth server will be used.

If neither is available, the original launch arguments will be preserved.


exeampleJVMarg

"-javaagent:authlib/DraslAgent-1.0-SNAPSHOT-all.jar" "-javaagent:authlib/authlib-injector.jar=https://example.com/authlib-injector" -Dmyauth.user=exampleUser -Dmyauth.pass=examplePassword "-Dmyauth.url.auth=https://example.com/authlib-injector/authserver/authenticate" "-Dmyauth.url.signout=https://example.com/authlib-injector/authserver/signout"