package com.reader.oghma.search;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.reader.oghma.R;
import com.reader.oghma.util.TagChipHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class GoogleBooksAdapter
        extends RecyclerView.Adapter<GoogleBooksAdapter.BookViewHolder> {

    public interface OnBookClickListener {
        void onBookClick(UnifiedBookItem book);
    }

    public interface OnTagClickListener {
        void onTagClick(String tag);
    }

    private final List<UnifiedBookItem> books =
            new ArrayList<>();

    private final OnBookClickListener listener;
    private final Consumer<String> openPreview;
    private OnTagClickListener tagClickListener;

    public GoogleBooksAdapter(
            OnBookClickListener listener,
            Consumer<String> openPreview
    ) {
        this.listener = listener;
        this.openPreview = openPreview;
    }

    public void setOnTagClickListener(OnTagClickListener listener) {
        this.tagClickListener = listener;
    }

    public void setBooks(
            List<UnifiedBookItem> newBooks
    ) {

        books.clear();

        if (newBooks != null) {
            books.addAll(newBooks);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view =
                LayoutInflater.from(
                        parent.getContext()
                ).inflate(
                        R.layout.item_google_book,
                        parent,
                        false
                );

        return new BookViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BookViewHolder holder,
            int position
    ) {

        UnifiedBookItem book =
                books.get(position);

        // -----------------------------
        // Title
        // -----------------------------

        holder.title.setText(
                book.title != null && !book.title.isEmpty()
                        ? book.title
                        : "Unknown title"
        );


        // -----------------------------
        // Author
        // -----------------------------

        holder.author.setText(
                book.author != null && !book.author.isEmpty()
                        ? book.author
                        : "Unknown author"
        );


        // -----------------------------
        // Published date
        // -----------------------------

        if (
                book.publishedDate != null
                        && !book.publishedDate.isEmpty()
        ) {

            holder.publishedDate.setText(
                    book.publishedDate
            );

        } else {

            holder.publishedDate.setText("");
        }


        // -----------------------------
        // Source & Status
        // -----------------------------

        if (book.isDownloadable) {
            String action = book.source == UnifiedBookItem.Source.BUNDLED
                    ? "Add offline" : "Download " + book.downloadFormat.toUpperCase(java.util.Locale.ROOT);
            holder.sourceStatus.setText(book.source.label + " • " + action);
            holder.sourceStatus.setTextColor(holder.itemView.getContext().getColor(R.color.success));
        } else if (book.previewUrl != null && !book.previewUrl.isEmpty()) {
            holder.sourceStatus.setText("Google Books • Preview only");
            holder.sourceStatus.setTextColor(0xFFA6ADC8);
        } else {
            holder.sourceStatus.setText("Google Books • Metadata only");
            holder.sourceStatus.setTextColor(0xFFA6ADC8);
        }


        // -----------------------------
        // Cover
        // -----------------------------

        String coverUrl = book.coverUrl;

        if (
                coverUrl != null
                        && !coverUrl.isEmpty()
        ) {

            if (coverUrl.startsWith("http://")) {

                coverUrl =
                        coverUrl.replaceFirst(
                                "http://",
                                "https://"
                        );
            }

            Glide.with(holder.cover.getContext())
                    .load(coverUrl)
                    .placeholder(
                            android.R.drawable.ic_menu_gallery
                    )
                    .error(
                            android.R.drawable.ic_menu_gallery
                    )
                    .into(holder.cover);

        } else {

            holder.cover.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );
        }


        // -----------------------------
        // Categories / Tags
        // -----------------------------

        holder.bookTagContainer.removeAllViews();
        List<String> categories = null;
        if (book.source == UnifiedBookItem.Source.GUTENBERG) {
            categories = book.categories;
        } else if (book.googleBookItem != null && book.googleBookItem.volumeInfo != null) {
            categories = book.googleBookItem.volumeInfo.categories;
        }

        if (categories != null && !categories.isEmpty()) {
            List<String> mappedTags = com.reader.oghma.api.metadata.TagNormalizer.map(categories);
            if (!mappedTags.isEmpty()) {
                holder.bookTagContainer.setVisibility(View.VISIBLE);
                int maxShow = 3;
                int total = mappedTags.size();
                int showCount = Math.min(total, maxShow);
                for (int i = 0; i < showCount; i++) {
                    String tag = mappedTags.get(i);
                    TextView chip = TagChipHelper.createChip(holder.itemView.getContext(), tag, 11f);
                    chip.setOnClickListener(v -> {
                        if (tagClickListener != null) {
                            tagClickListener.onTagClick(tag);
                        }
                    });
                    holder.bookTagContainer.addView(chip);
                }
                if (total > maxShow) {
                    int extra = total - maxShow;
                    TextView plusChip = TagChipHelper.createChip(holder.itemView.getContext(), "+" + extra, 11f);
                    holder.bookTagContainer.addView(plusChip);
                }
            } else {
                holder.bookTagContainer.setVisibility(View.GONE);
            }
        } else {
            holder.bookTagContainer.setVisibility(View.GONE);
        }

        boolean showPreview = book.isDownloadable && book.previewUrl != null && !book.previewUrl.isEmpty();
        holder.previewButton.setVisibility(showPreview ? View.VISIBLE : View.GONE);
        holder.previewButton.setOnClickListener(showPreview ? view -> openPreview.accept(book.previewUrl) : null);

        holder.itemView.setOnClickListener(
                v -> {

                    if (listener != null) {

                        listener.onBookClick(
                                book
                        );
                    }
                }
        );
    }

    @Override
    public int getItemCount() {

        return books.size();
    }

    static class BookViewHolder
            extends RecyclerView.ViewHolder {

        final ImageView cover;
        final TextView title;
        final TextView author;
        final TextView publishedDate;
        final LinearLayout bookTagContainer;
        final TextView sourceStatus;
        final View previewButton;

        BookViewHolder(
                @NonNull View itemView
        ) {

            super(itemView);

            cover =
                    itemView.findViewById(
                            R.id.bookCover
                    );

            title =
                    itemView.findViewById(
                            R.id.bookTitle
                    );

            author =
                    itemView.findViewById(
                            R.id.bookAuthor
                    );

            publishedDate =
                    itemView.findViewById(
                            R.id.bookPublishedDate
                    );

            bookTagContainer =
                    itemView.findViewById(
                            R.id.bookTagContainer
                    );

            previewButton = itemView.findViewById(R.id.googlePreviewButton);
            sourceStatus =
                    itemView.findViewById(
                            R.id.bookSourceStatus
                    );
        }
    }
}
