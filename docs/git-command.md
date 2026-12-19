# Git 使用规范

## 仓库信息

- 远端仓库：`git@github.com:shanjxniconi/Can-Vis-Project.git`
- HTTPS 地址：`https://github.com/shanjxniconi/Can-Vis-Project`
- 主分支：`master`
- 本地仓库根目录：`/Users/wilsonshan/CanVisProject`

本仓库包含整个 CanVis 工程：`CanVis-Back-End`（后端）与 `CanVis-Web-UI`（前端）。

## 首次建立远端（已完成，仅作记录）

```bash
cd /Users/wilsonshan/CanVisProject
git init -b master
git add .
git commit -m "Initial commit"
git remote add origin git@github.com:shanjxniconi/Can-Vis-Project.git
git push -u origin master
```

## 日常功能开发流程

每个工单（功能）都在独立分支上开发：

```bash
# 1. 回到 master 并确保是最新代码
git checkout master
git pull origin master

# 2. 创建并切换到工单分支
git checkout -b <工单名称>

# 3. 开发并提交
git add .
git commit -m "<本次改动的说明>"

# 4. 回到 master 并合并工单分支（保持默认合并提交消息）
git checkout master
git merge <工单名称>

# 5. 推送到远端 master
git push origin master
```

如需在合并前保持 master 最新：

```bash
git checkout master
git pull origin master
```

合并完成后可清理已合并的本地分支：

```bash
git branch -d <工单名称>
```

## 注意事项

- 功能开发不要在 `master` 上直接进行，始终先 `git checkout -b <工单名称>`。
- 合并时使用默认合并消息，不指定 `-m` 或 `--no-edit` 以外的参数。
- 若 `git merge` 出现冲突：手动解决冲突后执行 `git add <冲突文件>`、`git commit`，再继续 `git push origin master`。
- 首次推送或新克隆的仓库如需建立上游跟踪，可以使用 `git push -u origin master`。
- 拉取远端变更使用 `git pull origin master`；避免使用 `git push --force`。
- 提交前可用 `git status`、`git diff` 检查改动，确保 `target/`、`.idea/`、`node_modules/`、`.DS_Store` 等构建产物或本地文件不会被提交（已在 `.gitignore` 中排除）。
