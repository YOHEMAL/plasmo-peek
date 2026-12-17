[🇯🇵 日本語](./Readme_jp.md) / [🇺🇸 🇬🇧 English](./README.md)

# Plasmo Peek

Plasmo Voiceで話している人の顔とIDを、Minecraftの画面の左端か右端に表示します。初期設定では、誰かが話しているときだけ一覧が表示されます。

[Plasmo Peekをダウンロード](https://github.com/YOHEMAL/plasmo-peek/releases/latest) · Minecraft Java Edition 1.20〜26.4（Fabric）

![画面左端の一覧。話している人が先頭に、その下に話していない3人が薄く表示されています](docs/images/left.png)

## 導入方法

1. お使いのMinecraftに合うFabric Loader、Fabric API、[Plasmo Voice](https://modrinth.com/mod/plasmo-voice) を用意します。
2. [ダウンロードページ](https://github.com/YOHEMAL/plasmo-peek/releases/latest)の **Assets** から、Minecraftのバージョンが一致するファイルを1つ選びます。たとえば1.20.1なら、名前が `plasmo-peek-fabric-1.20.1-` で始まるファイルです。
3. ダウンロードした `.jar` ファイルを自分のMinecraftの `mods` フォルダーに入れ、Plasmo Voiceが使えるワールドに参加します。サーバーにPlasmo Peekを入れる必要はありません。

**更新する場合**は、古いファイルを新しいものと入れ替えてください。旧名のPlasmo Popperからも設定とキー割り当てを引き継げます。

## 表示を変える

ゲーム中に **K** キーを押すと設定画面が開きます。Mod Menuを使っている場合は、**Mod Menu → Plasmo Peek → 設定** からも開けます。

![Plasmo Peekの設定画面。右上に変更後の表示をプレビュー](docs/images/settings.png)

画面端のプレビューを見ながら調整できます。変更はその場で保存されるので、「完了」とEscキーのどちらで閉じても設定は残ります。

| 設定 | 選択肢 | 初期値 |
| --- | --- | --- |
| 話者を常に表示 | オフ、オン | オフ |
| 表示内容 | [アイコン＋ID](docs/images/right.png)、[アイコンのみ](docs/images/icons.png)、[IDのみ](docs/images/ids.png) | アイコン＋ID |
| 話していない人の不透明度 | 1〜99%（1%刻み） | 30% |
| 表示サイズ | 50〜200%（1%刻み） | 100% |
| 表示位置 | 左、右 | 左 |
| 縦位置 | [中央揃え](docs/images/left.png)、[上揃え](docs/images/left-top.png) | 中央揃え |

「表示サイズ」のスライダーを動かすと、アイコンやIDを含む一覧全体の大きさが変わります。

### 自分や近くの人を常に表示する

「**話者を常に表示**」をオンにすると、話していないときも自分と近くのPlasmo Voice利用者が薄く表示されます。周りに誰もいないときも[自分のアイコンやID](docs/images/proximity-ended.png)が残ります。

[話し始めた人](docs/images/left.png)は一覧の先頭に移り、不透明度が100%になります。話し終わると元の位置に戻ります。話していない人の見え方は[スライダー](docs/images/opacity-preview.png)で調整できます。

不透明度の表示例　[1%](docs/images/opacity-1.png) · [30%](docs/images/idle.png) · [65%](docs/images/opacity-65.png) · [99%](docs/images/opacity-99.png)

## よくある質問

### 一覧にいる人の声が聞こえないのはなぜ？

話していない人を表示する範囲は、Plasmo Voiceで自分が設定した近距離チャットの距離で決まります。相手が声の届く距離を短く設定していると、一覧に表示されていても声が届かないことがあります。

グループ通話などで範囲外の人の声が聞こえるときは、その人も話している間だけ表示されます。

### 自分や相手が表示されないときは？

- 自分も相手も、マイクをミュートしているときやボイスチャットを無効にしているときは表示されません。サーバーでミュートされている場合も同じです。
- 特定の相手だけが表示されないときは、その人を個別にミュートしていないか、音量をゼロにしていないか確認してください。
- 近距離チャットをミュートするか音量をゼロにすると、自分を含めて話していない人は全員非表示になります。
- F1で画面表示を隠したときや、メニュー、デバッグ画面、プレイヤーリストを開いている間は、一覧も消えます。

### IDの末尾の「...」や一覧の「+15」は何？

IDが11文字以上のときは、先頭の7文字に `...` が付きます。たとえば `BluePenguin` は `BluePen...` と表示されます。

一覧の下にある数字は、画面に収まらなかった人数です。[この例の「+15」](docs/images/overflow-chat.png)は、ほかに15人いることを示しています。

### 話者の一覧が二重に表示されるときは？

Plasmo Voiceの設定で、一覧が重複しているチャンネルのオーバーレイをオフにしてください。

### 設定を開くキーは変えられる？

Minecraftの「キー割り当て」で「マルチプレイ」の欄を探し、「Plasmo Peek の設定を開く」に好きなキーを割り当ててください。

### 自分の声は録音される？

Plasmo Peekがマイクの音声を録音したり解析したりすることはありません。
