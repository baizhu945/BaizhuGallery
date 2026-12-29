package org.fossifymigration.baizhu.gallery.adapters

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Icon
import android.text.TextUtils
import android.view.Menu
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RelativeLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bumptech.glide.Glide
import com.google.gson.Gson
import com.qtalk.recyclerviewfastscroller.RecyclerViewFastScroller
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.adapters.MyRecyclerViewAdapter
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.FolderLockingNoticeDialog
import org.fossify.commons.dialogs.PropertiesDialog
import org.fossify.commons.dialogs.RenameItemDialog
import org.fossify.commons.dialogs.RenameItemsDialog
import org.fossify.commons.dialogs.SecurityDialog
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.doesThisOrParentHaveNoMedia
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.handleDeletePasswordProtection
import org.fossify.commons.extensions.handleLockedFolderOpening
import org.fossify.commons.extensions.isAStorageRootFolder
import org.fossify.commons.extensions.isExternalStorageManager
import org.fossify.commons.extensions.isGif
import org.fossify.commons.extensions.isImageFast
import org.fossify.commons.extensions.isMediaFile
import org.fossify.commons.extensions.isRawFast
import org.fossify.commons.extensions.isSvg
import org.fossify.commons.extensions.isVideoFast
import org.fossify.commons.extensions.isVisible
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FAVORITES
import org.fossify.commons.helpers.SHOW_ALL_TABS
import org.fossify.commons.helpers.SORT_BY_CUSTOM
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isRPlus
import org.fossify.commons.interfaces.ItemMoveCallback
import org.fossify.commons.interfaces.ItemTouchHelperContract
import org.fossify.commons.interfaces.StartReorderDragListener
import org.fossify.commons.models.FileDirItem
import org.fossify.commons.views.MyRecyclerView
import org.fossifymigration.baizhu.gallery.R
import org.fossifymigration.baizhu.gallery.activities.MediaActivity
import org.fossifymigration.baizhu.gallery.databinding.DirectoryItemGridRoundedCornersBinding
import org.fossifymigration.baizhu.gallery.databinding.DirectoryItemGridSquareBinding
import org.fossifymigration.baizhu.gallery.databinding.DirectoryItemListBinding
import org.fossifymigration.baizhu.gallery.dialogs.ConfirmDeleteFolderDialog
import org.fossifymigration.baizhu.gallery.dialogs.ExcludeFolderDialog
import org.fossifymigration.baizhu.gallery.dialogs.PickMediumDialog
import org.fossifymigration.baizhu.gallery.extensions.claimHiddenPaths
import org.fossifymigration.baizhu.gallery.extensions.config
import org.fossifymigration.baizhu.gallery.extensions.directoryDB
import org.fossifymigration.baizhu.gallery.extensions.emptyAndDisableTheRecycleBin
import org.fossifymigration.baizhu.gallery.extensions.emptyTheRecycleBin
import org.fossifymigration.baizhu.gallery.extensions.favoritesDB
import org.fossifymigration.baizhu.gallery.extensions.forgetHiddenPaths
import org.fossifymigration.baizhu.gallery.extensions.getHiddenMediaFilter
import org.fossifymigration.baizhu.gallery.extensions.getShortcutImage
import org.fossifymigration.baizhu.gallery.extensions.isThisOrParentFolderHidden
import org.fossifymigration.baizhu.gallery.extensions.loadImage
import org.fossifymigration.baizhu.gallery.extensions.mediaDB
import org.fossifymigration.baizhu.gallery.extensions.runFolderVisibilityBatch
import org.fossifymigration.baizhu.gallery.extensions.showRecycleBinEmptyingDialog
import org.fossifymigration.baizhu.gallery.extensions.tryCopyMoveFilesTo
import org.fossifymigration.baizhu.gallery.helpers.GalleryExecutors
import com.squareup.picasso.Picasso
import java.util.WeakHashMap
import org.fossifymigration.baizhu.gallery.helpers.DIRECTORY
import org.fossifymigration.baizhu.gallery.helpers.FOLDER_MEDIA_CNT_BRACKETS
import org.fossifymigration.baizhu.gallery.helpers.FOLDER_MEDIA_CNT_LINE
import org.fossifymigration.baizhu.gallery.helpers.FOLDER_STYLE_ROUNDED_CORNERS
import org.fossifymigration.baizhu.gallery.helpers.FOLDER_STYLE_SQUARE
import org.fossifymigration.baizhu.gallery.helpers.LOCATION_INTERNAL
import org.fossifymigration.baizhu.gallery.helpers.LOCATION_SD
import org.fossifymigration.baizhu.gallery.helpers.PATH
import org.fossifymigration.baizhu.gallery.helpers.RECYCLE_BIN
import org.fossifymigration.baizhu.gallery.helpers.ROUNDED_CORNERS_BIG
import org.fossifymigration.baizhu.gallery.helpers.ROUNDED_CORNERS_NONE
import org.fossifymigration.baizhu.gallery.helpers.ROUNDED_CORNERS_SMALL
import org.fossifymigration.baizhu.gallery.helpers.TYPE_GIFS
import org.fossifymigration.baizhu.gallery.helpers.TYPE_IMAGES
import org.fossifymigration.baizhu.gallery.helpers.TYPE_RAWS
import org.fossifymigration.baizhu.gallery.helpers.TYPE_SVGS
import org.fossifymigration.baizhu.gallery.helpers.TYPE_VIDEOS
import org.fossifymigration.baizhu.gallery.interfaces.DirectoryOperationsListener
import org.fossifymigration.baizhu.gallery.models.AlbumCover
import org.fossifymigration.baizhu.gallery.models.Directory
import java.io.File
import java.util.Collections

class DirectoryAdapter(
    activity: BaseSimpleActivity,
    var dirs: ArrayList<Directory>,
    val listener: DirectoryOperationsListener?,
    recyclerView: MyRecyclerView,
    val isPickIntent: Boolean,
    val swipeRefreshLayout: SwipeRefreshLayout? = null,
    itemClick: (Any) -> Unit
) :
    MyRecyclerViewAdapter(activity, recyclerView, itemClick), ItemTouchHelperContract,
    RecyclerViewFastScroller.OnPopupTextUpdate {

    private val config = activity.config
    private val isListViewType = config.viewTypeFolders == VIEW_TYPE_LIST
    private var pinnedFolders = config.pinnedFolders
    private var scrollHorizontally = config.scrollHorizontally
    private var animateGifs = config.animateGifs
    private var cropThumbnails = config.cropThumbnails
    private var groupDirectSubfolders = config.groupDirectSubfolders
    private val rowIndex = AdapterRowIndex()
    private var renderRows = snapshot(dirs)
    private val imageKeys = WeakHashMap<ImageView, List<Any?>>()
    private var pendingDirs: ArrayList<Directory>? = null
    private val lockedFolderPaths = HashSet<String>()
    private var isDragAndDropping = false
    private var startReorderDragListener: StartReorderDragListener? = null

    private var showMediaCount = config.showFolderMediaCount
    private var folderStyle = config.folderStyle
    private var limitFolderTitle = config.limitFolderTitle
    var directorySorting = config.directorySorting
    var dateFormat = config.dateFormat
    var timeFormat = activity.getTimeFormat()

    init {
        setupDragListener(true)
        rebuildIndex()
        fillLockedFolders()
    }

    override fun getActionMenuId() = R.menu.cab_directories

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = when {
            isListViewType -> DirectoryItemListBinding.inflate(layoutInflater, parent, false)
            folderStyle == FOLDER_STYLE_SQUARE -> DirectoryItemGridSquareBinding.inflate(layoutInflater, parent, false)
            else -> DirectoryItemGridRoundedCornersBinding.inflate(layoutInflater, parent, false)
        }

        return createViewHolder(binding.root)
    }

    override fun onBindViewHolder(holder: MyRecyclerViewAdapter.ViewHolder, position: Int) {
        val dir = dirs.getOrNull(position) ?: return
        holder.bindView(dir, true, !isPickIntent) { itemView, adapterPosition ->
            setupView(itemView, dir, holder)
        }
        bindViewHolder(holder)
    }

    override fun getItemCount() = dirs.size

    override fun prepareActionMode(menu: Menu) {
        val selectedPaths = getSelectedPaths()
        if (selectedPaths.isEmpty()) {
            return
        }

        val isOneItemSelected = isOneItemSelected()
        menu.apply {
            findItem(R.id.cab_move_to_top).isVisible = isDragAndDropping
            findItem(R.id.cab_move_to_bottom).isVisible = isDragAndDropping

            findItem(R.id.cab_delete).apply {
                isVisible = canDeleteSelection(selectedPaths)
                isEnabled = isVisible
            }
            findItem(R.id.cab_rename).isVisible = !selectedPaths.contains(FAVORITES) && !selectedPaths.contains(RECYCLE_BIN)
            findItem(R.id.cab_change_cover_image).isVisible = isOneItemSelected

            findItem(R.id.cab_lock).isVisible = selectedPaths.any { !config.isFolderProtected(it) }
            findItem(R.id.cab_unlock).isVisible = selectedPaths.any { config.isFolderProtected(it) }

            findItem(R.id.cab_empty_recycle_bin).isVisible = isOneItemSelected && selectedPaths.first() == RECYCLE_BIN
            findItem(R.id.cab_empty_disable_recycle_bin).isVisible = isOneItemSelected && selectedPaths.first() == RECYCLE_BIN

            findItem(R.id.cab_create_shortcut).isVisible = isOneItemSelected

            checkHiddenClaimVisibility(this, selectedPaths)
            checkHideBtnVisibility(this, selectedPaths)
            checkPinBtnVisibility(this, selectedPaths)
        }
    }

    override fun actionItemPressed(id: Int) {
        if (selectedKeys.isEmpty()) {
            return
        }

        when (id) {
            R.id.cab_move_to_top -> moveSelectedItemsToTop()
            R.id.cab_move_to_bottom -> moveSelectedItemsToBottom()
            R.id.cab_properties -> showProperties()
            R.id.cab_rename -> renameDir()
            R.id.cab_pin -> pinFolders(true)
            R.id.cab_unpin -> pinFolders(false)
            R.id.cab_change_order -> changeOrder()
            R.id.cab_empty_recycle_bin -> tryEmptyRecycleBin(true)
            R.id.cab_empty_disable_recycle_bin -> emptyAndDisableRecycleBin()
            R.id.cab_hide -> toggleFoldersVisibility(true)
            R.id.cab_unhide -> toggleFoldersVisibility(false)
            R.id.cab_claim_hidden -> changeHiddenClaim(true)
            R.id.cab_forget_hidden -> changeHiddenClaim(false)
            R.id.cab_exclude -> tryExcludeFolder()
            R.id.cab_lock -> tryLockFolder()
            R.id.cab_unlock -> unlockFolder()
            R.id.cab_copy_to -> copyFilesTo()
            R.id.cab_move_to -> moveFilesTo()
            R.id.cab_select_all -> selectAll()
            R.id.cab_create_shortcut -> tryCreateShortcut()
            R.id.cab_delete -> askConfirmDelete()
            R.id.cab_select_photo -> tryChangeAlbumCover(false)
            R.id.cab_use_default -> tryChangeAlbumCover(true)
        }
    }

    override fun getSelectableItemCount() = dirs.size

    override fun getIsItemSelectable(position: Int) = true

    override fun getItemSelectionKey(position: Int) = dirs.getOrNull(position)?.path?.let(rowIndex::key)

    override fun getItemKeyPosition(key: Int) = rowIndex.position(key)

    override fun onActionModeCreated() {}

    override fun onActionModeDestroyed() {
        if (isDragAndDropping) {
            notifyDataSetChanged()

            val reorderedFoldersList = dirs.map { it.path }
            config.customFoldersOrder = TextUtils.join("|||", reorderedFoldersList)
            config.directorySorting = SORT_BY_CUSTOM
        }

        isDragAndDropping = false
        renderRows = snapshot(dirs)
        rebuildIndex()
        pendingDirs?.let { pending ->
            pendingDirs = null
            val byPath = pending.associateBy { it.path }
            val ordered = dirs.mapNotNull { byPath[it.path] }.toCollection(ArrayList())
            val existing = dirs.mapTo(HashSet()) { it.path }
            ordered.addAll(pending.filter { it.path !in existing })
            updateDirs(ordered)
        }
    }

    override fun onViewRecycled(holder: ViewHolder) {
        super.onViewRecycled(holder)
        if (!activity.isDestroyed) {
            val thumbnail = bindItem(holder.itemView).dirThumbnail
            imageKeys.remove(thumbnail)
            Glide.with(activity).clear(thumbnail)
            Picasso.get().cancelRequest(thumbnail)
        }
    }

    private fun checkHideBtnVisibility(menu: Menu, selectedPaths: ArrayList<String>) {
        menu.findItem(R.id.cab_hide).isVisible =
            (!isRPlus() || isExternalStorageManager()) && selectedPaths.any { !it.doesThisOrParentHaveNoMedia(HashMap(), null) }

        menu.findItem(R.id.cab_unhide).isVisible =
            (!isRPlus() || isExternalStorageManager()) && selectedPaths.any { it.doesThisOrParentHaveNoMedia(HashMap(), null) }
    }

    private fun checkHiddenClaimVisibility(menu: Menu, selectedPaths: ArrayList<String>) {
        val filter = activity.getHiddenMediaFilter()
        val paths = selectedPaths.filter { it != FAVORITES && it != RECYCLE_BIN && !config.isFolderProtected(it) }
        menu.findItem(R.id.cab_claim_hidden).isVisible = paths.any {
            it !in config.userHiddenFolders && filter.isHidden("${it.trimEnd('/')}/gallery-origin-probe.jpg")
        }
        menu.findItem(R.id.cab_forget_hidden).isVisible = paths.any { it in config.userHiddenFolders }
    }

    private fun changeHiddenClaim(claim: Boolean) {
        val paths = getSelectedPaths().filter {
            it != FAVORITES && it != RECYCLE_BIN && !config.isFolderProtected(it)
        }
        val changed = {
            finishActMode()
            listener?.refreshItems()
            Unit
        }
        if (claim) {
            activity.claimHiddenPaths(paths, folders = true, onChanged = changed)
        } else {
            activity.forgetHiddenPaths(paths, folders = true, onChanged = changed)
        }
    }

    private fun checkPinBtnVisibility(menu: Menu, selectedPaths: ArrayList<String>) {
        val pinnedFolders = config.pinnedFolders
        menu.findItem(R.id.cab_pin).isVisible = selectedPaths.any { !pinnedFolders.contains(it) }
        menu.findItem(R.id.cab_unpin).isVisible = selectedPaths.any { pinnedFolders.contains(it) }
    }

    private fun moveSelectedItemsToTop() {
        selectedKeys.toMutableList().reversed().forEach { key ->
            val position = rowIndex.position(key)
            val tempItem = dirs[position]
            dirs.removeAt(position)
            dirs.add(0, tempItem)
            rebuildIndex()
        }

        notifyDataSetChanged()
    }

    private fun moveSelectedItemsToBottom() {
        selectedKeys.forEach { key ->
            val position = rowIndex.position(key)
            val tempItem = dirs[position]
            dirs.removeAt(position)
            dirs.add(dirs.size, tempItem)
            rebuildIndex()
        }

        notifyDataSetChanged()
    }

    private fun showProperties() {
        if (selectedKeys.size <= 1) {
            val path = getFirstSelectedItemPath() ?: return
            if (path != FAVORITES && path != RECYCLE_BIN) {
                activity.handleLockedFolderOpening(path) { success ->
                    if (success) {
                        PropertiesDialog(activity, path, config.shouldShowHidden)
                    }
                }
            }
        } else {
            PropertiesDialog(activity, getSelectedPaths().filter {
                it != FAVORITES && it != RECYCLE_BIN && !config.isFolderProtected(it)
            }.toMutableList(), config.shouldShowHidden)
        }
    }

    private fun renameDir() {
        if (selectedKeys.size == 1) {
            val firstDir = getFirstSelectedItem() ?: return
            val sourcePath = firstDir.path
            val dir = File(sourcePath)
            if (activity.isAStorageRootFolder(dir.absolutePath)) {
                activity.toast(org.fossify.commons.R.string.rename_folder_root)
                return
            }

            activity.handleLockedFolderOpening(sourcePath) { success ->
                if (success) {
                    RenameItemDialog(activity, dir.absolutePath) {
                        config.remapUserHiddenPaths(sourcePath, it)
                        activity.runOnUiThread {
                            firstDir.apply {
                                path = it
                                name = it.getFilenameFromPath()
                                tmb = File(it, tmb.getFilenameFromPath()).absolutePath
                            }
                            updateDirs(dirs)
                            ensureBackgroundThread {
                                try {
                                    activity.directoryDB.updateDirectoryAfterRename(firstDir.tmb, firstDir.name, firstDir.path, sourcePath)
                                    listener?.refreshItems()
                                } catch (e: Exception) {
                                    activity.showErrorToast(e)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val paths = getSelectedPaths().filter { !activity.isAStorageRootFolder(it) && !config.isFolderProtected(it) } as ArrayList<String>
            RenameItemsDialog(activity, paths) {
                listener?.refreshItems()
            }
        }
    }

    private fun toggleFoldersVisibility(hide: Boolean) {
        val selectedPaths = getSelectedPaths()
        if (hide && selectedPaths.contains(RECYCLE_BIN)) {
            config.showRecycleBinAtFolders = false
            if (selectedPaths.size == 1) {
                listener?.refreshItems()
                finishActMode()
            }
        }

        if (hide) {
            if (config.wasHideFolderTooltipShown) {
                hideFolders(selectedPaths)
            } else {
                config.wasHideFolderTooltipShown = true
                ConfirmationDialog(activity, activity.getString(R.string.hide_folder_description)) {
                    hideFolders(selectedPaths)
                }
            }
        } else {
            if (selectedPaths.any { it.isThisOrParentFolderHidden() }) {
                ConfirmationDialog(activity, "", R.string.cant_unhide_folder, org.fossify.commons.R.string.ok, 0) {}
                return
            }

            runFolderVisibility(selectedPaths, false)
        }
    }

    private fun hideFolders(paths: ArrayList<String>) = runFolderVisibility(paths, true)

    private fun runFolderVisibility(paths: Collection<String>, hide: Boolean) {
        val realPaths = paths.filter { it != FAVORITES && it != RECYCLE_BIN }
        if (realPaths.isEmpty()) return
        val runBatch: (Collection<String>) -> Unit = { unlocked ->
            activity.runFolderVisibilityBatch(unlocked.toList(), hide) {
                finishActMode()
                listener?.refreshItems()
            }
        }
        if (hide) {
            var remaining = realPaths.size
            val unlocked = ArrayList<String>()
            realPaths.forEach { path ->
                activity.handleLockedFolderOpening(path) { success ->
                    if (success) unlocked.add(path)
                    remaining--
                    if (remaining == 0) runBatch(unlocked)
                }
            }
        } else {
            handleLockedFolderOpeningForFolders(realPaths, runBatch)
        }
    }

    private fun tryEmptyRecycleBin(askConfirmation: Boolean) {
        if (askConfirmation) {
            activity.showRecycleBinEmptyingDialog {
                emptyRecycleBin()
            }
        } else {
            emptyRecycleBin()
        }
    }

    private fun emptyRecycleBin() {
        activity.handleLockedFolderOpening(RECYCLE_BIN) { success ->
            if (success) {
                activity.emptyTheRecycleBin {
                    listener?.refreshItems()
                }
            }
        }
    }

    private fun emptyAndDisableRecycleBin() {
        activity.handleLockedFolderOpening(RECYCLE_BIN) { success ->
            if (success) {
                activity.showRecycleBinEmptyingDialog {
                    activity.emptyAndDisableTheRecycleBin {
                        listener?.refreshItems()
                    }
                }
            }
        }
    }

    private fun tryExcludeFolder() {
        val selectedPaths = getSelectedPaths()
        val paths = selectedPaths.filter { it != PATH && it != RECYCLE_BIN && it != FAVORITES }.toSet()
        if (selectedPaths.contains(RECYCLE_BIN)) {
            config.showRecycleBinAtFolders = false
            if (selectedPaths.size == 1) {
                listener?.refreshItems()
                finishActMode()
            }
        }

        if (paths.size == 1) {
            ExcludeFolderDialog(activity, paths.toMutableList()) {
                listener?.refreshItems()
                finishActMode()
            }
        } else if (paths.size > 1) {
            config.addExcludedFolders(paths)
            listener?.refreshItems()
            finishActMode()
        }
    }

    private fun tryLockFolder() {
        if (config.wasFolderLockingNoticeShown) {
            lockFolder()
        } else {
            FolderLockingNoticeDialog(activity) {
                lockFolder()
            }
        }
    }

    private fun lockFolder() {
        SecurityDialog(activity, "", SHOW_ALL_TABS) { hash, type, success ->
            if (success) {
                getSelectedPaths().filter { !config.isFolderProtected(it) }.forEach {
                    config.addFolderProtection(it, hash, type)
                    lockedFolderPaths.add(it)
                }

                listener?.refreshItems()
                finishActMode()
            }
        }
    }

    private fun unlockFolder() {
        val paths = getSelectedPaths()
        val firstPath = paths.first()
        val tabToShow = config.getFolderProtectionType(firstPath)
        val hashToCheck = config.getFolderProtectionHash(firstPath)
        SecurityDialog(activity, hashToCheck, tabToShow) { hash, type, success ->
            if (success) {
                paths.filter { config.isFolderProtected(it) && config.getFolderProtectionType(it) == tabToShow && config.getFolderProtectionHash(it) == hashToCheck }
                    .forEach {
                        config.removeFolderProtection(it)
                        lockedFolderPaths.remove(it)
                    }

                listener?.refreshItems()
                finishActMode()
            }
        }
    }

    private fun pinFolders(pin: Boolean) {
        if (pin) {
            config.addPinnedFolders(getSelectedPaths().toHashSet())
        } else {
            config.removePinnedFolders(getSelectedPaths().toHashSet())
        }

        pinnedFolders = config.pinnedFolders
        listener?.recheckPinnedFolders()
    }

    private fun changeOrder() {
        isDragAndDropping = true
        notifyDataSetChanged()
        actMode?.invalidate()

        if (startReorderDragListener == null) {
            val touchHelper = ItemTouchHelper(ItemMoveCallback(this, true))
            touchHelper.attachToRecyclerView(recyclerView)

            startReorderDragListener = object : StartReorderDragListener {
                override fun requestDrag(viewHolder: RecyclerView.ViewHolder) {
                    touchHelper.startDrag(viewHolder)
                }
            }
        }
    }

    private fun copyFilesTo() {
        handleLockedFolderOpeningForFolders(getSelectedPaths()) {
            copyMoveTo(it, true)
        }
    }

    private fun moveFilesTo() {
        activity.handleDeletePasswordProtection {
            handleLockedFolderOpeningForFolders(getSelectedPaths()) {
                copyMoveTo(it, false)
            }
        }
    }

    private fun copyMoveTo(selectedPaths: Collection<String>, isCopyOperation: Boolean) {
        val folders = selectedPaths.toList()
        val showHidden = config.shouldShowHidden
        val hiddenFilter = activity.getHiddenMediaFilter()
        val filter = config.filterMedia
        GalleryExecutors.media.execute {
            val result = runCatching {
                val items = ArrayList<FileDirItem>()
                folders.forEach { folder ->
                    File(folder).listFiles()?.forEach { file ->
                        val path = file.absolutePath
                        val allowedType = (file.isImageFast() && filter and TYPE_IMAGES != 0) ||
                            (file.isVideoFast() && filter and TYPE_VIDEOS != 0) ||
                            (file.isGif() && filter and TYPE_GIFS != 0) ||
                            (file.isRawFast() && filter and TYPE_RAWS != 0) ||
                            (file.isSvg() && filter and TYPE_SVGS != 0)
                        val visible = showHidden || !file.name.startsWith('.')
                        val eligible = !file.isDirectory && path.isMediaFile() && allowedType
                        if (eligible && visible && hiddenFilter.matches(path)) {
                            items.add(FileDirItem(path, file.name))
                        }
                    }
                }
                items
            }
            activity.runOnUiThread {
                if (!activity.isDestroyed && !activity.isFinishing) {
                    result.fold(onSuccess = { items ->
                        if (items.isNotEmpty()) {
                            activity.tryCopyMoveFilesTo(items, isCopyOperation) {
                                config.tempFolderPath = ""
                                listener?.refreshItems()
                                finishActMode()
                            }
                        }
                    }, onFailure = { activity.showErrorToast(it as? Exception ?: Exception(it)) })
                }
            }
        }
    }

    private fun tryCreateShortcut() {
        activity.handleLockedFolderOpening(getFirstSelectedItemPath() ?: "") { success ->
            if (success) {
                createShortcut()
            }
        }
    }

    private fun createShortcut() {
        val manager = activity.getSystemService(ShortcutManager::class.java)
        if (manager.isRequestPinShortcutSupported) {
            val dir = getFirstSelectedItem() ?: return
            val path = dir.path
            val drawable = resources.getDrawable(R.drawable.shortcut_image).mutate()
            val coverThumbnail = config.parseAlbumCovers().firstOrNull { it.tmb == dir.path }?.tmb ?: dir.tmb
            activity.getShortcutImage(coverThumbnail, drawable) {
                val intent = Intent(activity, MediaActivity::class.java)
                intent.action = Intent.ACTION_VIEW
                intent.flags = intent.flags or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                intent.putExtra(DIRECTORY, path)

                val shortcut = ShortcutInfo.Builder(activity, path)
                    .setShortLabel(dir.name)
                    .setIcon(Icon.createWithBitmap(drawable.convertToBitmap()))
                    .setIntent(intent)
                    .build()

                manager.requestPinShortcut(shortcut, null)
            }
        }
    }

    private fun canDeleteSelection(paths: Collection<String>): Boolean {
        return !config.isHiddenMediaFilteringActive || paths.none { it == FAVORITES || it == RECYCLE_BIN }
    }

    private fun askConfirmDelete() {
        if (!canDeleteSelection(getSelectedPaths())) {
            return
        }
        when {
            config.isDeletePasswordProtectionOn -> activity.handleDeletePasswordProtection {
                deleteFolders()
            }

            config.skipDeleteConfirmation -> deleteFolders()
            else -> {
                val itemsCnt = selectedKeys.size
                if (itemsCnt == 1 && getSelectedItems().first().isRecycleBin()) {
                    ConfirmationDialog(
                        activity,
                        "",
                        org.fossify.commons.R.string.empty_recycle_bin_confirmation,
                        org.fossify.commons.R.string.yes,
                        org.fossify.commons.R.string.no
                    ) {
                        deleteFolders()
                    }
                    return
                }

                val items = if (itemsCnt == 1) {
                    val folder = getSelectedPaths().first().getFilenameFromPath()
                    "\"$folder\""
                } else {
                    resources.getQuantityString(org.fossify.commons.R.plurals.delete_items, itemsCnt, itemsCnt)
                }

                val fileDirItem = getFirstSelectedItem() ?: return
                val baseString = if (!config.useRecycleBin || config.tempSkipRecycleBin || (isOneItemSelected() && fileDirItem.areFavorites())) {
                    org.fossify.commons.R.string.deletion_confirmation
                } else {
                    org.fossify.commons.R.string.move_to_recycle_bin_confirmation
                }

                val question = String.format(resources.getString(baseString), items)
                val warning = resources.getQuantityString(org.fossify.commons.R.plurals.delete_warning, itemsCnt, itemsCnt)
                ConfirmDeleteFolderDialog(activity, question, warning) {
                    deleteFolders()
                }
            }
        }
    }

    private fun deleteFolders() {
        if (selectedKeys.isEmpty() || !canDeleteSelection(getSelectedPaths())) {
            return
        }

        val SAFPath = getFirstSelectedItemPath() ?: return
        val selectedDirs = getSelectedItems()
        val selectedPaths = selectedDirs.map { it.path }
        activity.handleSAFDialog(SAFPath) {
            if (!it) {
                return@handleSAFDialog
            }

            activity.handleSAFDialogSdk30(SAFPath) {
                if (!it || !canDeleteSelection(selectedPaths)) {
                    return@handleSAFDialogSdk30
                }

                var foldersToDelete = ArrayList<File>(selectedKeys.size)
                selectedDirs.forEach {
                    if (it.areFavorites() || it.isRecycleBin()) {
                        if (it.isRecycleBin()) {
                            tryEmptyRecycleBin(false)
                        } else {
                            ensureBackgroundThread {
                                if (canDeleteSelection(selectedPaths)) {
                                    activity.mediaDB.clearFavorites()
                                    activity.favoritesDB.clearFavorites()
                                    listener?.refreshItems()
                                }
                            }
                        }

                        if (selectedKeys.size == 1) {
                            finishActMode()
                        }
                    } else {
                        foldersToDelete.add(File(it.path))
                    }
                }

                handleLockedFolderOpeningForFolders(foldersToDelete.map { it.absolutePath }) {
                    listener?.deleteFolders(it.map { File(it) }.toMutableList() as ArrayList<File>)
                }
            }
        }
    }

    private fun handleLockedFolderOpeningForFolders(folders: Collection<String>, callback: (Collection<String>) -> Unit) {
        if (folders.size == 1) {
            activity.handleLockedFolderOpening(folders.first()) { success ->
                if (success) {
                    callback(folders)
                }
            }
        } else {
            val filtered = folders.filter { !config.isFolderProtected(it) }
            callback(filtered)
        }
    }

    private fun tryChangeAlbumCover(useDefault: Boolean) {
        activity.handleLockedFolderOpening(getFirstSelectedItemPath() ?: "") { success ->
            if (success) {
                changeAlbumCover(useDefault)
            }
        }
    }

    private fun changeAlbumCover(useDefault: Boolean) {
        if (selectedKeys.size != 1)
            return

        val path = getFirstSelectedItemPath() ?: return

        if (useDefault) {
            val albumCovers = getAlbumCoversWithout(path)
            storeCovers(albumCovers)
        } else {
            pickMediumFrom(path, path)
        }
    }

    private fun pickMediumFrom(targetFolder: String, path: String) {
        PickMediumDialog(activity, path) {
            if (File(it).isDirectory) {
                pickMediumFrom(targetFolder, it)
            } else {
                val albumCovers = getAlbumCoversWithout(path)
                val cover = AlbumCover(targetFolder, it)
                albumCovers.add(cover)
                storeCovers(albumCovers)
            }
        }
    }

    private fun getAlbumCoversWithout(path: String) = config.parseAlbumCovers().filterNot { it.path == path } as ArrayList

    private fun storeCovers(albumCovers: ArrayList<AlbumCover>) {
        config.albumCovers = Gson().toJson(albumCovers)
        finishActMode()
        listener?.refreshItems()
    }

    private fun getSelectedItems() = selectedKeys.mapNotNull { getItemWithKey(it) } as ArrayList<Directory>

    private fun getSelectedPaths() = getSelectedItems().map { it.path } as ArrayList<String>

    private fun getFirstSelectedItem() = getItemWithKey(selectedKeys.first())

    private fun getFirstSelectedItemPath() = getFirstSelectedItem()?.path

    private fun getItemWithKey(key: Int): Directory? = dirs.getOrNull(rowIndex.position(key))

    private fun rebuildIndex() = rowIndex.rebuild(dirs.map { it.path })

    private fun snapshot(items: List<Directory>): List<AdapterRow> {
        val pinned = config.pinnedFolders
        return items.map {
            AdapterRow(it.path, listOf(
                it.path, it.tmb, it.name, it.mediaCnt, it.modified, it.taken, it.size,
                it.location, it.types, it.sortValue, it.subfoldersCount, it.subfoldersMediaCount,
                it.containsMediaFilesDirectly, config.isFolderProtected(it.path), pinned.contains(it.path)
            ))
        }
    }

    private fun fillLockedFolders() {
        lockedFolderPaths.clear()
        dirs.map { it.path }.filter { config.isFolderProtected(it) }.forEach {
            lockedFolderPaths.add(it)
        }
    }

    fun updateDirs(newDirs: ArrayList<Directory>) {
        val directories = ArrayList(newDirs)
        if (isDragAndDropping) {
            pendingDirs = ArrayList(directories.map { it.copy() })
            return
        }
        val oldRows = renderRows
        val newRows = snapshot(directories)
        val previous = dirs.associateBy { it.path }
        val oldByIdentity = oldRows.associateBy { it.identity }
        dirs = directories
        rebuildIndex()
        fillLockedFolders()
        pinnedFolders = config.pinnedFolders
        renderRows = newRows
        if (oldRows != newRows) {
            finishActMode()
            dispatchRowChanges(this, oldRows, newRows)
        }
        dirs.forEachIndexed { index, directory ->
            if (previous[directory.path] !== directory &&
                oldByIdentity[newRows[index].identity] == newRows[index]
            ) {
                notifyItemChanged(index, true)
            }
        }
    }

    fun updateAnimateGifs(animateGifs: Boolean) {
        this.animateGifs = animateGifs
        notifyItemRangeChanged(0, itemCount, true)
    }

    fun updateCropThumbnails(cropThumbnails: Boolean) {
        this.cropThumbnails = cropThumbnails
        notifyItemRangeChanged(0, itemCount, true)
    }

    private fun setupView(view: View, directory: Directory, holder: ViewHolder) {
        val isSelected = selectedKeys.contains(rowIndex.key(directory.path))
        bindItem(view).apply {
            dirPath?.text = "${directory.path.substringBeforeLast("/")}/"
            dirCheck.beVisibleIf(isSelected)
            if (isSelected) {
                dirCheck.background?.applyColorFilter(properPrimaryColor)
                dirCheck.applyColorFilter(contrastColor)
            }

            if (isListViewType) {
                dirHolder.isSelected = isSelected
            }

            if (scrollHorizontally && !isListViewType && folderStyle == FOLDER_STYLE_ROUNDED_CORNERS) {
                (dirThumbnail.layoutParams as RelativeLayout.LayoutParams).addRule(RelativeLayout.ABOVE, dirName.id)

                val photoCntParams = (photoCnt.layoutParams as RelativeLayout.LayoutParams)
                val nameParams = (dirName.layoutParams as RelativeLayout.LayoutParams)
                nameParams.removeRule(RelativeLayout.BELOW)

                if (config.showFolderMediaCount == FOLDER_MEDIA_CNT_LINE) {
                    nameParams.addRule(RelativeLayout.ABOVE, photoCnt.id)
                    nameParams.removeRule(RelativeLayout.ALIGN_PARENT_BOTTOM)

                    photoCntParams.removeRule(RelativeLayout.BELOW)
                    photoCntParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                } else {
                    nameParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                }
            }

            setupThumbnail(this, directory)

            dirPin.beVisibleIf(pinnedFolders.contains(directory.path))
            dirLocation.beVisibleIf(directory.location != LOCATION_INTERNAL)
            if (dirLocation.isVisible()) {
                dirLocation.setImageResource(if (directory.location == LOCATION_SD) org.fossify.commons.R.drawable.ic_sd_card_vector else org.fossify.commons.R.drawable.ic_usb_vector)
            }

            photoCnt.text = directory.subfoldersMediaCount.toString()
            photoCnt.beVisibleIf(showMediaCount == FOLDER_MEDIA_CNT_LINE)

            if (limitFolderTitle) {
                dirName.setSingleLine()
                dirName.ellipsize = TextUtils.TruncateAt.MIDDLE
            }

            var nameCount = directory.name
            if (showMediaCount == FOLDER_MEDIA_CNT_BRACKETS) {
                nameCount += " (${directory.subfoldersMediaCount})"
            }

            if (groupDirectSubfolders) {
                if (directory.subfoldersCount > 1) {
                    nameCount += " [${directory.subfoldersCount}]"
                }
            }

            dirName.text = nameCount

            if (isListViewType || folderStyle == FOLDER_STYLE_ROUNDED_CORNERS) {
                photoCnt.setTextColor(textColor)
                dirName.setTextColor(textColor)
                dirLocation.applyColorFilter(textColor)
            }

            if (isListViewType) {
                dirPath?.setTextColor(textColor)
                dirPin.applyColorFilter(textColor)
                dirLocation.applyColorFilter(textColor)
                dirDragHandle.beVisibleIf(isDragAndDropping)
            } else {
                dirDragHandleWrapper?.beVisibleIf(isDragAndDropping)
            }

            if (isDragAndDropping) {
                dirDragHandle.applyColorFilter(textColor)
                dirDragHandle.setOnTouchListener { v, event ->
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        startReorderDragListener?.requestDrag(holder)
                    }
                    false
                }
            }
        }
    }

    private fun setupThumbnail(binding: DirectoryItemBinding, directory: Directory) = binding.apply {
        if (lockedFolderPaths.contains(directory.path)) {
            imageKeys.remove(dirThumbnail)
            Glide.with(activity).clear(dirThumbnail)
            Picasso.get().cancelRequest(dirThumbnail)
            dirThumbnail.setImageDrawable(null)
            dirLock.beVisible()
            dirLock.background = ColorDrawable(root.context.getProperBackgroundColor())
            dirLock.applyColorFilter(root.context.getProperBackgroundColor().getContrastColor())
        } else {
            dirLock.beGone()
            val thumbnailType = thumbnailType(directory.tmb)
            val roundedCorners = when {
                isListViewType -> ROUNDED_CORNERS_SMALL
                folderStyle == FOLDER_STYLE_SQUARE -> ROUNDED_CORNERS_NONE
                else -> ROUNDED_CORNERS_BIG
            }
            dirThumbnail.setBackgroundResource(
                when (roundedCorners) {
                    ROUNDED_CORNERS_SMALL -> R.drawable.placeholder_rounded_small
                    ROUNDED_CORNERS_BIG -> R.drawable.placeholder_rounded_big
                    else -> R.drawable.placeholder_square
                }
            )

            // Use the same content signature for request reuse and Glide invalidation.
            val signature = directory.getKey()
            val imageKey = listOf(
                directory.tmb, thumbnailType, signature, scrollHorizontally,
                animateGifs, cropThumbnails, roundedCorners
            )
            if (imageKeys[dirThumbnail] != imageKey) {
                imageKeys[dirThumbnail] = imageKey
                Glide.with(activity).clear(dirThumbnail)
                Picasso.get().cancelRequest(dirThumbnail)
                activity.loadImage(
                    type = thumbnailType,
                    path = directory.tmb,
                    target = dirThumbnail,
                    horizontalScroll = scrollHorizontally,
                    animateGifs = animateGifs,
                    cropThumbnails = cropThumbnails,
                    roundCorners = roundedCorners,
                    signature = signature,
                    onError = {
                        if (imageKeys[dirThumbnail] === imageKey) {
                            if (thumbnailType == TYPE_GIFS) imageKeys.remove(dirThumbnail)
                            dirThumbnail.scaleType = ImageView.ScaleType.CENTER
                            dirThumbnail.setImageDrawable(
                                AppCompatResources.getDrawable(activity, R.drawable.ic_vector_warning_colored)
                            )
                        }
                    }
                )
            }
        }
    }

    private fun thumbnailType(path: String) = when {
        path.isVideoFast() -> TYPE_VIDEOS
        path.isGif() -> TYPE_GIFS
        path.isRawFast() -> TYPE_RAWS
        path.isSvg() -> TYPE_SVGS
        else -> TYPE_IMAGES
    }

    override fun onRowMoved(fromPosition: Int, toPosition: Int) {
        if (fromPosition < toPosition) {
            for (i in fromPosition until toPosition) {
                Collections.swap(dirs, i, i + 1)
            }
        } else {
            for (i in fromPosition downTo toPosition + 1) {
                Collections.swap(dirs, i, i - 1)
            }
        }

        rebuildIndex()
        notifyItemMoved(fromPosition, toPosition)
    }

    override fun onRowSelected(myViewHolder: ViewHolder?) {
        swipeRefreshLayout?.isEnabled = false
    }

    override fun onRowClear(myViewHolder: ViewHolder?) {
        swipeRefreshLayout?.isEnabled = activity.config.enablePullToRefresh
    }

    override fun onChange(position: Int) = dirs.getOrNull(position)?.getBubbleText(directorySorting, activity, dateFormat, timeFormat) ?: ""

    private fun bindItem(view: View): DirectoryItemBinding {
        return when {
            isListViewType -> DirectoryItemListBinding.bind(view).toItemBinding()
            folderStyle == FOLDER_STYLE_SQUARE -> DirectoryItemGridSquareBinding.bind(view).toItemBinding()
            else -> DirectoryItemGridRoundedCornersBinding.bind(view).toItemBinding()
        }
    }
}
