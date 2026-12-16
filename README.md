# Plasmo Popper

Plasmo Voiceの話者を画面の左端または右端に並べる、Minecraft用のクライアント専用Fabric Modです。発話中の人だけを表示するか、近くにいる相手も薄く表示するかを選べます。

![左側の中央に、発話中のBluePen...と待機中の2人を表示](docs/images/left.png)

## 導入

1. Minecraft Java Editionのバージョンに合うFabric Loader、Fabric API、[Plasmo Voice](https://modrinth.com/mod/plasmo-voice) を用意します。
2. 対応するPlasmo PopperのJARを1つだけ、クライアントの `mods` フォルダーに入れます。更新時は古いバージョンのJARと入れ替えます。末尾が `-sources.jar` のファイルは開発用です。
3. Plasmo Voiceが使えるワールドに参加します。サーバー側にPlasmo Popperを追加する必要はありません。

| Minecraft | 配布用JAR | Mod Menu（任意） |
| --- | --- | --- |
| 26.3 | `plasmo-popper-fabric-26.3-0.2.0.jar` | 21.0.0 |
| 26.2 | `plasmo-popper-fabric-26.2-0.2.0.jar` | 20.0.3 |

Java 25、Fabric Loader 0.19.5、各Minecraft版のFabric API 0.161.0を使用しています。Plasmo Voiceは2.1.17と2.2.1で動作を検証しています。

## 表示設定

ゲーム中に **K** を押すか、**Mod Menu → Plasmo Popper → 設定** を開きます。キーはMinecraftのキー割り当ての「マルチプレイ」で変更できます。

![右上にプレビューがある設定画面](docs/images/settings.png)

ボタンやスライダーで変更すると、画面端のプレビューにすぐ反映されます。「完了」で保存し、「キャンセル」またはEscで変更を破棄します。

| 設定 | 選択肢 | 初期値 |
| --- | --- | --- |
| 話者を常に表示 | オフ、オン | オフ |
| 表示内容 | [アイコン＋ID](docs/images/right.png)、[アイコンのみ](docs/images/icons.png)、[IDのみ](docs/images/ids.png) | アイコン＋ID |
| 話していない人の不透明度 | 1〜99%（1%刻み） | 30% |
| 表示位置 | 左、右 | 左 |
| 縦位置 | [中央揃え](docs/images/left.png)、[上揃え](docs/images/left-top.png) | 中央揃え |

「話者を常に表示」をオンにすると、[不透明度のスライダー](docs/images/opacity-preview.png)が使えます。ヘッド・ID・背景が一緒に変わります。常時表示をオフにしても数値は保持されます。

[1%の表示例](docs/images/opacity-1.png) ・ [30%の表示例](docs/images/left.png) ・ [65%の表示例](docs/images/opacity-65.png) ・ [99%の表示例](docs/images/opacity-99.png)

設定は `config/plasmo_popper.properties` に保存されます。旧版の「上」は「左・上揃え」に引き継がれます。画面上端の横一列表示は廃止しました。

### 話者を常に表示

- **オフ** では自分が送信中のときと、相手の音声が聞こえているときだけ該当する人を表示します。
- **オン** では、自分のPlasmo Voiceで設定した近距離チャットの距離内にいる、Plasmo Voice接続中の相手も表示します。[発話していない相手](docs/images/idle.png)はスライダーで選んだ不透明度で表示されます。[発話中の人](docs/images/left.png)は不透明度100%で一覧の先頭に移り、話し終わると元の位置に戻ります。
- 近くの一覧からは、サーバーでミュート中、マイクをミュート中、音声を無効化中、こちらで個別にミュートまたは音量をゼロにした相手を除きます。距離外へ移動したり接続を切ったりすると一覧から外れます。近距離チャンネルをミュートした場合も待機中の相手を表示しません。
- どちらの設定でも自分は送信中だけ表示します。グループ通話などで距離外から聞こえる相手は発話中に表示します。複数の音声経路で同じ人が聞こえても1行にまとめます。Plasmo Popperはマイク音声を解析・録音しません。

### 表示の仕様

- IDは10文字まで表示します。11文字以上は先頭7文字と `...` で表示し、たとえば `BluePenguin` は `BluePen...` になります。スキンが取得できない場合は標準スキンを使います。
- 画面の高さに収まる人数を表示し、残りは `+数字` で示します。[チャットと重なっても](docs/images/overflow-chat.png)、ボスバーやスコアボードが出ても表示位置は動きません。
- F1でHUDを隠したときや、メニュー、デバッグ画面、プレイヤーリストを開いている間は非表示になります。
- Plasmo Voice標準のオーバーレイも表示される場合は、Plasmo Voice側で対象チャンネルの表示をオフにできます。

## ビルドと検証

JDK 25でプロジェクトのルートから実行します。Windowsでは `./gradlew` を `gradlew.bat` に読み替えてください。

```sh
./gradlew build -PminecraftVersion=26.3
./gradlew build -PminecraftVersion=26.2
./gradlew runClientGameTest -PminecraftVersion=26.3 -PvoiceVersion=2.2.1
./gradlew runClientGameTest -PminecraftVersion=26.2 -PvoiceVersion=2.1.17 -PwithoutModMenu
```

JARの出力先は `build/libs/` です。既定の対象は26.3とPlasmo Voice 2.2.1です。テスト用のPlasmo Voiceの版を変えても配布用JARの名前は変わりません。バージョンごとの依存関係は `build.gradle` の `targets` にあります。

クライアントテストでは内蔵サーバーとPlasmo Voiceを起動し、テスト用の無音フレームをローカルで送信して[近距離音声の受信中](docs/images/proximity.png)と[終了後](docs/images/proximity-ended.png)を確認します。近距離の判定、接続・切断、各種ミュート、発話による並べ替えには、テスト用のプレイヤー、接続情報、発話状態を使います。実際の複数クライアント間の通話は検証していません。画像は実行ごとに `build/run/clientGameTest/screenshots/` に出力されます。このページの画像はMinecraft 26.3とPlasmo Voice 2.2.1で撮影しました。
