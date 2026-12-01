package com.reader.oghma.library;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.reader.oghma.R;
import com.reader.oghma.data.entity.Book;
import com.reader.oghma.data.entity.Tag;
import com.reader.oghma.util.AuthorUtils;
import com.reader.oghma.util.TagChipHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BookAdapter
        extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    private OnBookClickListener onBookClickListener;
    private OnBookMoreClickListener onBookMoreClickListener;

    private final List<Book> books =
            new ArrayList<>();

    private Map<Integer, List<Tag>> bookTagsMap = new HashMap<>();

    private boolean gridMode = false;

    private final android.util.LruCache<String, Bitmap> coverCache =
            new android.util.LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 16)) {
                @Override
                protected int sizeOf(String key, Bitmap bitmap) {
                    return bitmap.getByteCount() / 1024;
                }
            };

    private final ExecutorService coverExecutor = Executors.newFixedThreadPool(2);

    public BookAdapter() {
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return books.get(position).bookId;
    }


    // =========================================================
    // Books
    // =========================================================

    public void setBooks(List<Book> newBooks) {
        List<Book> oldBooks = new ArrayList<>(books);
        Map<Integer, List<Tag>> oldTags = new HashMap<>(bookTagsMap);

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldBooks.size();
            }

            @Override
            public int getNewListSize() {
                return newBooks == null ? 0 : newBooks.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldBooks.get(oldItemPosition).bookId == newBooks.get(newItemPosition).bookId;
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                Book o = oldBooks.get(oldItemPosition);
                Book n = newBooks.get(newItemPosition);
                if (o.bookId != n.bookId || o.isBookmarked != n.isBookmarked) return false;
                if (!java.util.Objects.equals(o.title, n.title)) return false;
                if (!java.util.Objects.equals(o.author, n.author)) return false;
                if (!java.util.Objects.equals(o.coverPath, n.coverPath)) return false;
                if (!java.util.Objects.equals(o.format, n.format)) return false;

                List<Tag> oTags = oldTags.get(o.bookId);
                List<Tag> nTags = bookTagsMap.get(n.bookId);
                if (oTags == null) oTags = Collections.emptyList();
                if (nTags == null) nTags = Collections.emptyList();
                if (oTags.size() != nTags.size()) return false;
                for (int i = 0; i < oTags.size(); i++) {
                    if (!java.util.Objects.equals(oTags.get(i).name, nTags.get(i).name)) return false;
                }
                return true;
            }
        });

        books.clear();
        if (newBooks != null) {
            books.addAll(newBooks);
        }
        diffResult.dispatchUpdatesTo(this);
    }

    public void setBookTags(Map<Integer, List<Tag>> map) {
        if (map != null) {
            this.bookTagsMap = map;
        } else {
            this.bookTagsMap.clear();
        }
        setBooks(new ArrayList<>(books));
    }


    // =========================================================
    // View mode
    // =========================================================

    public void setGridMode(boolean gridMode) {

        this.gridMode = gridMode;

        notifyDataSetChanged();
    }


    // =========================================================
    // Normal book click
    // =========================================================

    public interface OnBookClickListener {

        void onBookClick(Book book);
    }


    public void setOnBookClickListener(
            OnBookClickListener listener
    ) {

        this.onBookClickListener = listener;
    }


    // =========================================================
    // Three-dot menu click
    // =========================================================

    public interface OnBookMoreClickListener {

        void onBookMoreClick(Book book);
    }


    public void setOnBookMoreClickListener(
            OnBookMoreClickListener listener
    ) {

        this.onBookMoreClickListener = listener;
    }

    public interface OnTagClickListener {
        void onTagClick(Tag tag);
    }

    public interface OnTagLongClickListener {
        void onTagLongClick(Tag tag);
    }

    private OnTagClickListener onTagClickListener;
    private OnTagLongClickListener onTagLongClickListener;

    public void setOnTagClickListener(OnTagClickListener listener) {
        this.onTagClickListener = listener;
    }

    public void setOnTagLongClickListener(OnTagLongClickListener listener) {
        this.onTagLongClickListener = listener;
    }


    // =========================================================
    // RecyclerView view type
    // =========================================================

    @Override
    public int getItemViewType(int position) {

        if (gridMode) {
            return 1;
        }

        return 0;
    }


    // =========================================================
    // Create ViewHolder
    // =========================================================

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        int layout;

        if (viewType == 1) {

            // Grid card
            layout = R.layout.item_book_grid;

        } else {

            // List card
            layout = R.layout.item_book;
        }


        View view =
                LayoutInflater
                        .from(parent.getContext())
                        .inflate(
                                layout,
                                parent,
                                false
                        );


        return new BookViewHolder(view);
    }


    // =========================================================
    // Bind book data
    // =========================================================

    @Override
    public void onBindViewHolder(
            @NonNull BookViewHolder holder,
            int position
    ) {

        Book book =
                books.get(position);


        // -----------------------------------------------------
        // Title
        // -----------------------------------------------------

        holder.bookTitle.setText(
                book.title != null
                        ? book.title
                        : "Untitled"
        );


        // -----------------------------------------------------
        // Author
        // -----------------------------------------------------

        String cleanAuthor = AuthorUtils.cleanAuthor(book.author);
        if (AuthorUtils.isUnknownOrEmpty(cleanAuthor)) {
            holder.bookAuthor.setVisibility(View.GONE);
        } else {
            holder.bookAuthor.setVisibility(View.VISIBLE);
            holder.bookAuthor.setText(cleanAuthor);
        }


        // -----------------------------------------------------
        // Format
        // -----------------------------------------------------

        String format = book.format != null ? book.format.toUpperCase(java.util.Locale.ROOT) : "BOOK";
        holder.bookFormat.setText(book.catalogueSource == null
                ? format : format + " • " + book.catalogueSource);


        // -----------------------------------------------------
        // Tags
        // -----------------------------------------------------

        List<Tag> tags = bookTagsMap.get(book.bookId);
        holder.bookTagContainer.removeAllViews();
        if (tags == null || tags.isEmpty()) {
            holder.bookTagContainer.setVisibility(View.GONE);
        } else {
            holder.bookTagContainer.setVisibility(View.VISIBLE);
            holder.bookTagContainer.setMinimumHeight(TagChipHelper.dpToPx(holder.itemView.getContext(), 24));
            holder.bookTagContainer.setTag(book.bookId);

            int availableWidth = holder.bookTagContainer.getWidth() - holder.bookTagContainer.getPaddingLeft() - holder.bookTagContainer.getPaddingRight();
            if (availableWidth <= 0) {
                availableWidth = holder.itemView.getWidth() - TagChipHelper.dpToPx(holder.itemView.getContext(), 48);
            }

            if (holder.bookTagContainer.getWidth() > 0 && availableWidth > 0) {
                bindDynamicChips(holder.bookTagContainer, tags, availableWidth, book);
            } else {
                holder.bookTagContainer.post(() -> {
                    if (holder.bookTagContainer.getTag() == null || (int) holder.bookTagContainer.getTag() != book.bookId) {
                        return;
                    }
                    int w = holder.bookTagContainer.getWidth() - holder.bookTagContainer.getPaddingLeft() - holder.bookTagContainer.getPaddingRight();
                    if (w <= 0) {
                        w = holder.itemView.getWidth() - TagChipHelper.dpToPx(holder.itemView.getContext(), 48);
                    }
                    bindDynamicChips(holder.bookTagContainer, tags, w, book);
                });
            }
        }


        // -----------------------------------------------------
        // Cover
        // -----------------------------------------------------

        loadCover(
                holder.bookCover,
                book.coverPath
        );


        // -----------------------------------------------------
        // Open book
        // -----------------------------------------------------

        holder.itemView.setOnClickListener(
                v -> {

                    if (onBookClickListener != null) {

                        onBookClickListener.onBookClick(
                                book
                        );
                    }
                }
        );


        // -----------------------------------------------------
        // Three-dot menu
        // -----------------------------------------------------

        holder.bookMoreButton.setOnClickListener(
                v -> {

                    if (onBookMoreClickListener != null) {

                        onBookMoreClickListener.onBookMoreClick(
                                book
                        );
                    }
                }
        );
    }


    // =========================================================
    // Load cover
    // =========================================================

    private void loadCover(
            ImageView imageView,
            String coverPath
    ) {
        imageView.setTag(coverPath);

        if (coverPath == null || coverPath.isEmpty()) {
            imageView.setImageDrawable(null);
            return;
        }

        Bitmap cached = coverCache.get(coverPath);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        File coverFile = new File(coverPath);
        if (!coverFile.exists()) {
            imageView.setImageDrawable(null);
            return;
        }

        imageView.setImageDrawable(null);

        coverExecutor.execute(() -> {
            if (!coverPath.equals(imageView.getTag())) {
                return;
            }
            try {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(coverFile.getAbsolutePath(), opts);

                int targetW = 300;
                int targetH = 450;
                int sampleSize = 1;
                if (opts.outWidth > targetW || opts.outHeight > targetH) {
                    int halfW = opts.outWidth / 2;
                    int halfH = opts.outHeight / 2;
                    while ((halfW / sampleSize) >= targetW && (halfH / sampleSize) >= targetH) {
                        sampleSize *= 2;
                    }
                }
                opts.inJustDecodeBounds = false;
                opts.inSampleSize = sampleSize;
                opts.inPreferredConfig = Bitmap.Config.RGB_565;
                Bitmap bmp = BitmapFactory.decodeFile(coverFile.getAbsolutePath(), opts);

                if (bmp != null) {
                    coverCache.put(coverPath, bmp);
                    android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
                    mainHandler.post(() -> {
                        if (coverPath.equals(imageView.getTag())) {
                            imageView.setImageBitmap(bmp);
                        }
                    });
                }
            } catch (OutOfMemoryError oom) {
                System.gc();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }


    private void bindDynamicChips(LinearLayout container, List<Tag> tags, int availableWidth, Book book) {
        container.removeAllViews();
        Context context = container.getContext();
        int margin = TagChipHelper.dpToPx(context, 4);

        if (tags.size() == 1) {
            Tag tag = tags.get(0);
            TextView chip = TagChipHelper.createChip(context, tag.name, 11f);
            chip.setMaxWidth(availableWidth);
            chip.setOnClickListener(v -> {
                if (onTagClickListener != null) onTagClickListener.onTagClick(tag);
            });
            chip.setOnLongClickListener(v -> {
                if (onTagLongClickListener != null) onTagLongClickListener.onTagLongClick(tag);
                return true;
            });
            container.addView(chip);
            return;
        }

        List<View> chipsToAdd = new ArrayList<>();
        int fitCount = 0;
        int usedWidth = 0;

        for (int i = 0; i < tags.size(); i++) {
            Tag tag = tags.get(i);
            TextView chip = TagChipHelper.createChip(context, tag.name, 11f);
            chip.setMaxWidth(TagChipHelper.dpToPx(context, 120));
            chip.setOnClickListener(v -> {
                if (onTagClickListener != null) {
                    onTagClickListener.onTagClick(tag);
                }
            });
            chip.setOnLongClickListener(v -> {
                if (onTagLongClickListener != null) {
                    onTagLongClickListener.onTagLongClick(tag);
                }
                return true;
            });
            chip.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                         View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int w = chip.getMeasuredWidth() + margin;

            int remaining = tags.size() - i;
            int plusWidth = 0;
            if (remaining > 1) {
                TextView plusChip = TagChipHelper.createChip(context, "+" + remaining, 11f);
                plusChip.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                                 View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                plusWidth = plusChip.getMeasuredWidth() + margin;
            }

            if (usedWidth + w + (remaining > 1 ? plusWidth : 0) <= availableWidth || fitCount == 0) {
                usedWidth += w;
                chipsToAdd.add(chip);
                fitCount++;
            } else {
                if (fitCount == 0) {
                    TextView plusChip = TagChipHelper.createChip(context, "+" + (tags.size() - 1), 11f);
                    plusChip.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                    int pWidth = plusChip.getMeasuredWidth() + margin;

                    int maxFirstWidth = availableWidth - pWidth - margin;
                    int allowedWidth = Math.max(TagChipHelper.dpToPx(context, 40), maxFirstWidth);

                    chip.setMaxWidth(allowedWidth);
                    chip.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                                 View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                    chipsToAdd.add(chip);
                    fitCount = 1;
                }
                break;
            }
        }

        for (View c : chipsToAdd) {
            container.addView(c);
        }

        if (fitCount < tags.size()) {
            int extra = tags.size() - fitCount;
            TextView plusChip = TagChipHelper.createChip(context, "+" + extra, 11f);
            plusChip.setOnClickListener(v -> {
                if (onBookMoreClickListener != null) {
                    onBookMoreClickListener.onBookMoreClick(book);
                }
            });
            container.addView(plusChip);
        }
    }

    @Override
    public int getItemCount() {

        return books.size();
    }


    // =========================================================
    // ViewHolder
    // =========================================================

    public static class BookViewHolder
            extends RecyclerView.ViewHolder {

        ImageView bookCover;

        ImageButton bookMoreButton;

        TextView bookTitle;
        TextView bookAuthor;
        TextView bookFormat;
        TextView bookPreview;
        LinearLayout bookTagContainer;


        public BookViewHolder(
                @NonNull View itemView
        ) {

            super(itemView);


            // Cover

            bookCover =
                    itemView.findViewById(
                            R.id.bookCover
                    );


            // Three-dot menu

            bookMoreButton =
                    itemView.findViewById(
                            R.id.bookMoreButton
                    );


            // Title

            bookTitle =
                    itemView.findViewById(
                            R.id.bookTitle
                    );


            // Author

            bookAuthor =
                    itemView.findViewById(
                            R.id.bookAuthor
                    );


            // Format

            bookFormat =
                    itemView.findViewById(
                            R.id.bookFormat
                    );


            // TXT preview

            bookPreview =
                    itemView.findViewById(
                            R.id.bookPreview
                    );

            // Tag container

            bookTagContainer =
                    itemView.findViewById(
                            R.id.bookTagContainer
                    );
        }
    }
}
