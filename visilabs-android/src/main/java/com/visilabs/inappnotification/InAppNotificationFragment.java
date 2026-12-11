package com.visilabs.inappnotification;

import androidx.fragment.app.Fragment;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.MultiTransformation;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.GranularRoundedCorners;
import com.google.gson.Gson;
import com.squareup.picasso.Picasso;
import com.visilabs.Visilabs;
import com.visilabs.android.R;
import com.visilabs.inApp.InAppSafeUtils;
import com.visilabs.android.databinding.FragmentInAppNotificationLbBinding;
import com.visilabs.android.databinding.FragmentInAppNotificationLmBinding;
import com.visilabs.android.databinding.FragmentInAppNotificationLtBinding;
import com.visilabs.android.databinding.FragmentInAppNotificationRbBinding;
import com.visilabs.android.databinding.FragmentInAppNotificationRmBinding;
import com.visilabs.android.databinding.FragmentInAppNotificationRtBinding;
import com.visilabs.mailSub.Report;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link InAppNotificationFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class InAppNotificationFragment extends Fragment {

    enum PositionOnScreen {
        TOP,
        MIDDLE,
        BOTTOM
    }

    enum Shape {
        CIRCLE,
        SHARP_EDGE,
        SOFT_EDGE
    }

    enum ButtonFunction {
        COPY, REDIRECT, COPY_REDIRECT
    }

    private static final String LOG_TAG = "InAppNotification";
    private static final String ARG_PARAM1 = "dataKey";
    private static final long AUTO_SCROLL_INTERVAL_MS = 5000L;
    /** Vertical space the dot row occupies at the bottom of a container. */
    private static final int DOTS_RESERVED_DP = 18;
    private static final int DOTS_BOTTOM_MARGIN_DP = 6;
    /**
     * The half circle tapers off towards its bottom edge, where it is too narrow to hold the
     * dots, so on that shape they sit a bit higher.
     */
    private static final int CIRCLE_DOTS_BOTTOM_MARGIN_DP = 14;

    private FragmentInAppNotificationLtBinding bindingLt;
    private FragmentInAppNotificationLmBinding bindingLm;
    private FragmentInAppNotificationLbBinding bindingLb;
    private FragmentInAppNotificationRtBinding bindingRt;
    private FragmentInAppNotificationRmBinding bindingRm;
    private FragmentInAppNotificationRbBinding bindingRb;

    private DrawerModel response = null;
    private ExtendedProps mExtendedProps = null;
    private boolean isRight = true;
    private PositionOnScreen positionOnScreen;
    private boolean isTopToBottom = true;
    private boolean isExpanded = false;
    private boolean isSmallImage = false;
    private Shape shape = Shape.SOFT_EDGE;
    private boolean isArrow = false;
    private boolean isMiniBackgroundImage = false;
    private boolean isMaxiBackgroundImage = false;
    private String staticCode = "";
    private ButtonFunction buttonFunction = ButtonFunction.COPY;

    /** The drawer items. Always holds at least one item. */
    private List<ExtendedProps> items = new ArrayList<>();
    private int currentItemIndex = 0;
    private final Handler autoScrollHandler = new Handler(Looper.getMainLooper());
    private Runnable autoScrollRunnable = null;
    private LinearLayout minimizedDots = null;
    private LinearLayout maximizedDots = null;
    private boolean mInvalid = false;


    public InAppNotificationFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param model Parameter 1.
     * @return A new instance of fragment InAppNotificationFragment.
     */
    public static InAppNotificationFragment newInstance(DrawerModel model) {
        InAppNotificationFragment fragment = new InAppNotificationFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PARAM1, model);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if(DrawerActive.isDrawerActive() == false) {
        if(savedInstanceState != null) {
            response = (DrawerModel) savedInstanceState.getSerializable("drawer");
        } else {
            response = (DrawerModel) getArguments().getSerializable(ARG_PARAM1);
        }

        if(response == null || response.getActionData() == null) {
            Log.e(LOG_TAG, "The data could not get properly!");
            mInvalid = true;
            endFragment();
        } else {
            try {
                mExtendedProps = new Gson().fromJson(new java.net.URI(response.
                        getActionData().getExtendedProps()).getPath(), ExtendedProps.class);
                buildItems();
            } catch (URISyntaxException e) {
                e.printStackTrace();
                mInvalid = true;
                endFragment();
            } catch (Exception e) {
                e.printStackTrace();
                mInvalid = true;
                endFragment();
            }
        }

        if (!mInvalid) {
            DrawerActive.setDrawerActive(true);
        }
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        if(DrawerViewActive.isDrawerViewActive() == false) {
        if (mInvalid || response == null || response.getActionData() == null || mExtendedProps == null) {
            return null;
        }
        View view;
        String pos = response.getActionData().getPos() != null ? response.getActionData().getPos() : "";
        String shapeStr = response.getActionData().getShape();

        isRight = !pos.equals("topLeft") &&
                !pos.equals("left") &&
                !pos.equals("bottomLeft");

        if(pos.equals("topRight") ||
                pos.equals("topLeft")) {
            positionOnScreen = PositionOnScreen.TOP;
        } else if(pos.equals("right") ||
                pos.equals("left")){
            positionOnScreen = PositionOnScreen.MIDDLE;
        } else {
            positionOnScreen = PositionOnScreen.BOTTOM;
        }

        refreshItemFlags();

        if("circle".equals(shapeStr)) {
            shape = Shape.CIRCLE;
        } else if ("roundedCorners".equals(shapeStr)) {
            shape = Shape.SOFT_EDGE;
        } else {
            shape = Shape.SHARP_EDGE;
        }

        if(isRight) {
            switch (positionOnScreen) {
                case TOP:
                    bindingRt = FragmentInAppNotificationRtBinding.inflate(inflater, container, false);
                    view = bindingRt.getRoot();
                    break;
                case MIDDLE:
                    bindingRm = FragmentInAppNotificationRmBinding.inflate(inflater, container, false);
                    view = bindingRm.getRoot();
                    break;
                default:
                    bindingRb = FragmentInAppNotificationRbBinding.inflate(inflater, container, false);
                    view = bindingRb.getRoot();
                    break;
            }
        } else {
            switch (positionOnScreen) {
                case TOP:
                    bindingLt = FragmentInAppNotificationLtBinding.inflate(inflater, container, false);
                    view = bindingLt.getRoot();
                    break;
                case MIDDLE:
                    bindingLm = FragmentInAppNotificationLmBinding.inflate(inflater, container, false);
                    view = bindingLm.getRoot();
                    break;
                default:
                    bindingLb = FragmentInAppNotificationLbBinding.inflate(inflater, container, false);
                    view = bindingLb.getRoot();
                    break;
            }
        }

        try {
            setupInitialView();
            setupItemNavigation();
            startAutoScroll();
        } catch (Exception e) {
            Log.e(LOG_TAG, "The drawer could not be rendered properly!", e);
            endFragment();
            return null;
        }
            DrawerViewActive.setDrawerViewActive(true);
            return view;
    }
        return null;

    }

    private void setupInitialView() {
        applyCurrentItem();
        if (response.getActionData().getReport() != null) {
            Report report = new Report();
            report.impression = response.getActionData().getReport().getImpression();
            Visilabs.CallAPI().trackActionImpression(report);
        }
    }

    /** Renders the item that is currently selected. Does not report an impression. */
    private void applyCurrentItem() {
        if(isRight) {
            switch (positionOnScreen) {
                case TOP:
                    adjustRt();
                    break;
                case MIDDLE:
                    adjustRm();
                    break;
                default:
                    adjustRb();
                    break;
            }
        } else {
            switch (positionOnScreen) {
                case TOP:
                    adjustLt();
                    break;
                case MIDDLE:
                    adjustLm();
                    break;
                default:
                    adjustLb();
                    break;
            }
        }
    }

    /**
     * Collects the drawer items. A payload without content_minimized_items describes a single item
     * through the extended props and the action data, so it is turned into a one item list.
     */
    private void buildItems() {
        List<ExtendedProps> parsedItems = mExtendedProps.getItems();

        items = new ArrayList<>();
        if (parsedItems == null || parsedItems.isEmpty()) {
            items.add(mExtendedProps);
        } else {
            items.addAll(parsedItems);
        }

        for (ExtendedProps item : items) {
            item.fillMissingContentFrom(response.getActionData());
        }

        currentItemIndex = 0;
        mExtendedProps = items.get(0);
    }

    /** Reads the flags that depend on the item that is currently shown. */
    private void refreshItemFlags() {
        isTopToBottom = mExtendedProps.getMiniTextOrientation() != null &&
                mExtendedProps.getMiniTextOrientation().equals("topToBottom");
        isSmallImage = mExtendedProps.getMiniImage() != null &&
                !mExtendedProps.getMiniImage().equals("");
        isArrow = mExtendedProps.getArrowColor() != null &&
                !mExtendedProps.getArrowColor().equals("");
        isMiniBackgroundImage = mExtendedProps.getMiniBackgroundImage() != null &&
                !mExtendedProps.getMiniBackgroundImage().equals("");
        isMaxiBackgroundImage = mExtendedProps.getMaxiBackgroundImage() != null &&
                !mExtendedProps.getMaxiBackgroundImage().equals("");
        // The redirect target, promo code and button behaviour are per item.
        buttonFunction = getButtonFunctionFromString(mExtendedProps.getButtonFunction());
        staticCode = mExtendedProps.getStaticCode() != null ? mExtendedProps.getStaticCode() : "";
    }

    private boolean hasMultipleItems() {
        return items != null && items.size() > 1;
    }

    private FrameLayout minimizedContainer() {
        boolean isCircle = shape == Shape.CIRCLE;
        if (isRight) {
            switch (positionOnScreen) {
                case TOP:
                    return isCircle ? bindingRt.smallCircleContainerRt : bindingRt.smallSquareContainerRt;
                case MIDDLE:
                    return isCircle ? bindingRm.smallCircleContainerRm : bindingRm.smallSquareContainerRm;
                default:
                    return isCircle ? bindingRb.smallCircleContainerRb : bindingRb.smallSquareContainerRb;
            }
        }
        switch (positionOnScreen) {
            case TOP:
                return isCircle ? bindingLt.smallCircleContainerLt : bindingLt.smallSquareContainerLt;
            case MIDDLE:
                return isCircle ? bindingLm.smallCircleContainerLm : bindingLm.smallSquareContainerLm;
            default:
                return isCircle ? bindingLb.smallCircleContainerLb : bindingLb.smallSquareContainerLb;
        }
    }

    private FrameLayout maximizedContainer() {
        if (isRight) {
            switch (positionOnScreen) {
                case TOP:
                    return bindingRt.bigContainerRt;
                case MIDDLE:
                    return bindingRm.bigContainerRm;
                default:
                    return bindingRb.bigContainerRb;
            }
        }
        switch (positionOnScreen) {
            case TOP:
                return bindingLt.bigContainerLt;
            case MIDDLE:
                return bindingLm.bigContainerLm;
            default:
                return bindingLb.bigContainerLb;
        }
    }

    private FrameLayout closeFrameLayout() {
        if (isRight) {
            switch (positionOnScreen) {
                case TOP:
                    return bindingRt.closeFrameLayoutRt;
                case MIDDLE:
                    return bindingRm.closeFrameLayoutRm;
                default:
                    return bindingRb.closeFrameLayoutRb;
            }
        }
        switch (positionOnScreen) {
            case TOP:
                return bindingLt.closeFrameLayoutLt;
            case MIDDLE:
                return bindingLm.closeFrameLayoutLm;
            default:
                return bindingLb.closeFrameLayoutLb;
        }
    }

    private View closeButton() {
        if (isRight) {
            switch (positionOnScreen) {
                case TOP:
                    return bindingRt.closeButtonRt;
                case MIDDLE:
                    return bindingRm.closeButtonRm;
                default:
                    return bindingRb.closeButtonRb;
            }
        }
        switch (positionOnScreen) {
            case TOP:
                return bindingLt.closeButtonLt;
            case MIDDLE:
                return bindingLm.closeButtonLm;
            default:
                return bindingLb.closeButtonLb;
        }
    }

    private void setupItemNavigation() {
        if (!hasMultipleItems()) {
            return;
        }
        boolean isCircle = shape == Shape.CIRCLE;
        // The half circle silhouette comes from a background that the text and image views
        // repeat at container size. Shrinking those views makes Android scale their copy of
        // the shape down, so its corners no longer line up and stick out of the circle near
        // the top. The strip therefore keeps its full height on that shape; its label is
        // centred and ends above the dots anyway.
        if (!isCircle) {
            reserveSpaceForDots(minimizedContainer());
        }
        reserveSpaceForDots(maximizedContainer());
        minimizedDots = addDots(minimizedContainer(),
                isCircle ? CIRCLE_DOTS_BOTTOM_MARGIN_DP : DOTS_BOTTOM_MARGIN_DP);
        maximizedDots = addDots(maximizedContainer(), DOTS_BOTTOM_MARGIN_DP);
        if (isCircle) {
            moveDotsInsideHalfCircle(minimizedDots);
        }
        updateDots();
        addSwipeDetection(minimizedContainer(), true);
        addSwipeDetection(maximizedContainer());
    }

    private void selectItem(int index) {
        if (!hasMultipleItems()) {
            return;
        }
        int itemCount = items.size();
        currentItemIndex = ((index % itemCount) + itemCount) % itemCount;
        mExtendedProps = items.get(currentItemIndex);
        refreshItemFlags();

        applyCurrentItem();
        restoreExpandedState();
        updateDots();
        // Restart the countdown so a manual change is not followed by an immediate automatic one.
        startAutoScroll();
    }

    /** The adjust methods always collapse the drawer, so an open drawer has to be reopened. */
    private void restoreExpandedState() {
        if (!isExpanded) {
            return;
        }
        maximizedContainer().setVisibility(View.VISIBLE);
        closeFrameLayout().setVisibility(View.VISIBLE);
        closeButton().setVisibility(View.VISIBLE);
    }

    /**
     * Shrinks the content so that it ends above the dots instead of sitting behind them.
     * The background image is the first child and is left alone so that it keeps filling the
     * container, which gives the dots a backdrop to sit on.
     */
    private void reserveSpaceForDots(FrameLayout container) {
        int reservedHeight = dpToPx(DOTS_RESERVED_DP);
        for (int index = 1; index < container.getChildCount(); index++) {
            View child = container.getChildAt(index);
            if (!(child.getLayoutParams() instanceof FrameLayout.LayoutParams)) {
                continue;
            }
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) child.getLayoutParams();
            params.bottomMargin += reservedHeight;
            child.setLayoutParams(params);
        }
    }

    private LinearLayout addDots(FrameLayout container, int bottomMarginDp) {
        LinearLayout dots = new LinearLayout(requireContext());
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);

        FrameLayout.LayoutParams containerParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        containerParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        containerParams.bottomMargin = dpToPx(bottomMarginDp);
        dots.setLayoutParams(containerParams);

        int dotSize = dpToPx(7);
        int halfSpacing = dpToPx(2);
        for (int index = 0; index < items.size(); index++) {
            final int itemIndex = index;
            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dotSize, dotSize);
            dotParams.setMarginStart(halfSpacing);
            dotParams.setMarginEnd(halfSpacing);
            dot.setLayoutParams(dotParams);
            dot.setOnClickListener(v -> selectItem(itemIndex));
            dots.addView(dot);
        }

        // Consumes taps that land between the dots so that the drawer does not open or close.
        dots.setOnClickListener(v -> { });
        container.addView(dots);
        return dots;
    }

    /**
     * The half circle fills only part of its container: the flat edge runs along the screen edge
     * and the curve bulges out from there, so the shape gets narrower towards the top and bottom.
     * Dots centred on the container therefore fall outside the filled area. This shifts them
     * towards the flat edge, to the middle of the width the circle still has at their height.
     */
    private void moveDotsInsideHalfCircle(LinearLayout dots) {
        float radius = getResources().getDimension(R.dimen.in_app_notification_small_radius);
        float containerHeight =
                getResources().getDimension(R.dimen.in_app_notification_small_circle_height);

        // Distance from the centre of the circle down to the lowest point of the dots.
        float distanceFromCentre = Math.min(
                containerHeight / 2f - dpToPx(CIRCLE_DOTS_BOTTOM_MARGIN_DP), radius);
        float widthAtDots = (float) Math.sqrt(
                Math.max(radius * radius - distanceFromCentre * distanceFromCentre, 0f));
        float offset = Math.max((radius - widthAtDots) / 2f, 0f);

        dots.setTranslationX(isRight ? offset : -offset);
    }

    private void updateDots() {
        updateDots(minimizedDots);
        updateDots(maximizedDots);
    }

    private void updateDots(LinearLayout dots) {
        if (dots == null) {
            return;
        }
        for (int index = 0; index < dots.getChildCount(); index++) {
            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.OVAL);
            background.setColor(index == currentItemIndex ? Color.WHITE : Color.argb(90, 255, 255, 255));
            background.setStroke(dpToPx(1), Color.argb(64, 0, 0, 0));
            dots.getChildAt(index).setBackground(background);
        }
    }

    private void addSwipeDetection(View view) {
        addSwipeDetection(view, false);
    }

    private void addSwipeDetection(View view, boolean horizontalOnly) {
        final float[] start = new float[2];
        // The minimized strip is only about 48dp wide, so a swipe there has to be recognized
        // over a shorter distance than in the maximized panel.
        final int threshold = dpToPx(horizontalOnly ? 16 : 24);

        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = event.getX();
                    start[1] = event.getY();
                    return false;
                case MotionEvent.ACTION_UP:
                    float deltaX = event.getX() - start[0];
                    float deltaY = event.getY() - start[1];
                    boolean isHorizontal = horizontalOnly || Math.abs(deltaX) >= Math.abs(deltaY);
                    float travel = isHorizontal ? deltaX : deltaY;
                    if (Math.abs(travel) > threshold) {
                        selectItem(currentItemIndex + (travel < 0 ? 1 : -1));
                        // Consuming the event keeps the swipe from also toggling the drawer.
                        return true;
                    }
                    return false;
                default:
                    return false;
            }
        });
    }

    private void startAutoScroll() {
        stopAutoScroll();
        if (!hasMultipleItems()) {
            return;
        }
        autoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isAdded()) {
                    return;
                }
                if (isExpanded) {
                    // Paused while the drawer is open; check again on the next tick.
                    autoScrollHandler.postDelayed(this, AUTO_SCROLL_INTERVAL_MS);
                } else {
                    selectItem(currentItemIndex + 1);
                }
            }
        };
        autoScrollHandler.postDelayed(autoScrollRunnable, AUTO_SCROLL_INTERVAL_MS);
    }

    private void stopAutoScroll() {
        if (autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
            autoScrollRunnable = null;
        }
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    private void adjustRt() {
        bindingRt.smallSquareContainerRt.setVisibility(View.VISIBLE);
        bindingRt.smallCircleContainerRt.setVisibility(View.VISIBLE);
        bindingRt.arrowSquareRt.setVisibility(View.VISIBLE);
        bindingRt.arrowCircleRt.setVisibility(View.VISIBLE);
        bindingRt.smallSquareTextRt.setVisibility(View.VISIBLE);
        bindingRt.smallCircleTextRt.setVisibility(View.VISIBLE);
        bindingRt.smallSquareImageRt.setVisibility(View.VISIBLE);
        bindingRt.smallCircleImageRt.setVisibility(View.VISIBLE);
        bindingRt.smallCircleBackgroundImageRt.setVisibility(View.VISIBLE);
        bindingRt.smallSquareBackgroundImageRt.setVisibility(View.VISIBLE);
        bindingRt.bigContainerRt.setVisibility(View.GONE);
        bindingRt.closeFrameLayoutRt.setVisibility(View.GONE);
        bindingRt.closeButtonRt.setOnClickListener(v -> endFragment());

        switch (shape) {
            case SHARP_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Picasso.get().load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRt.smallSquareBackgroundImageRt);
                    }
                } else {
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        bindingRt.smallSquareContainerRt.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        bindingRt.smallSquareContainerRt.setBackgroundColor(getResources().getColor(R.color.white));
                    }
                    bindingRt.smallSquareBackgroundImageRt.setVisibility(View.GONE);
                }
                bindingRt.smallCircleContainerRt.setVisibility(View.GONE);
                break;
            case SOFT_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(40f, 0f, 0f, 40f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRt.smallSquareBackgroundImageRt);
                    }
                } else {
                    bindingRt.smallSquareContainerRt.setBackgroundResource(R.drawable.rounded_corners_left);
                    bindingRt.smallSquareTextRt.setBackgroundResource(R.drawable.rounded_corners_left);
                    bindingRt.smallSquareImageRt.setBackgroundResource(R.drawable.rounded_corners_left);
                    GradientDrawable gd = (GradientDrawable) bindingRt.smallSquareContainerRt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gd.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gd.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdText = (GradientDrawable) bindingRt.smallSquareTextRt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdImage = (GradientDrawable) bindingRt.smallSquareImageRt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingRt.smallSquareBackgroundImageRt.setVisibility(View.GONE);
                }
                bindingRt.smallCircleContainerRt.setVisibility(View.GONE);
                break;
            case CIRCLE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(500f, 0f, 0f, 500f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRt.smallCircleBackgroundImageRt);
                    }
                } else {
                    bindingRt.smallCircleContainerRt.setBackgroundResource(R.drawable.left_half_circle);
                    bindingRt.smallCircleTextRt.setBackgroundResource(R.drawable.left_half_circle);
                    bindingRt.smallCircleImageRt.setBackgroundResource(R.drawable.left_half_circle);
                    GradientDrawable gdCircle = (GradientDrawable) bindingRt.smallCircleContainerRt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircle.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircle.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleText = (GradientDrawable) bindingRt.smallCircleTextRt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleImage = (GradientDrawable) bindingRt.smallCircleImageRt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingRt.smallCircleBackgroundImageRt.setVisibility(View.GONE);
                }
                bindingRt.smallSquareContainerRt.setVisibility(View.GONE);
                break;
        }

        if(shape == Shape.CIRCLE) {
            if(!isArrow) {
                bindingRt.arrowCircleRt.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingRt.arrowCircleRt.setText(getString(R.string.notification_left_arrow));
            } else {
                bindingRt.arrowCircleRt.setText(getString(R.string.notification_right_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingRt.arrowCircleRt.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingRt.arrowCircleRt.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                Glide.with(getActivity())
                        .asBitmap()
                        .transform(new MultiTransformation(new CenterCrop(),
                                new GranularRoundedCorners(500f, 0f, 0f, 500f)))
                        .load(mExtendedProps.getMiniImage())
                        .into(bindingRt.smallCircleImageRt);
                bindingRt.smallCircleTextRt.setVisibility(View.GONE);
            } else {
                bindingRt.smallCircleTextRt.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingRt.smallCircleTextRt.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingRt.smallCircleTextRt.setTextColor(getResources().getColor(R.color.white));
                }
                bindingRt.smallCircleTextRt.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingRt.smallCircleImageRt.setVisibility(View.GONE);
                bindingRt.smallCircleTextRt.topDown = isTopToBottom;
                bindingRt.smallCircleTextRt.isCircle = true;
                bindingRt.smallCircleTextRt.isRight = isRight;
            }

            bindingRt.smallCircleContainerRt.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingRt.closeFrameLayoutRt.setVisibility(View.GONE);
                    bindingRt.closeButtonRt.setVisibility(View.GONE);
                    bindingRt.bigContainerRt.setVisibility(View.GONE);
                    bindingRt.arrowCircleRt.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingRt.bigContainerRt.setVisibility(View.VISIBLE);
                    bindingRt.closeFrameLayoutRt.setVisibility(View.VISIBLE);
                    bindingRt.closeButtonRt.setVisibility(View.VISIBLE);
                    bindingRt.arrowCircleRt.setText(getString(R.string.notification_left_arrow));
                }
            });
        } else {
            if(!isArrow) {
                bindingRt.arrowSquareRt.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingRt.arrowSquareRt.setText(getString(R.string.notification_left_arrow));
            } else {
                bindingRt.arrowSquareRt.setText(getString(R.string.notification_right_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingRt.arrowSquareRt.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingRt.arrowSquareRt.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                if(shape == Shape.SOFT_EDGE) {
                    Glide.with(getActivity())
                            .asBitmap()
                            .transform(new MultiTransformation(new CenterCrop(),
                                    new GranularRoundedCorners(40f, 0f, 0f, 40f)))
                            .load(mExtendedProps.getMiniImage())
                            .into(bindingRt.smallSquareImageRt);
                } else {
                    Picasso.get().load(mExtendedProps.getMiniImage())
                            .into(bindingRt.smallSquareImageRt);
                }
                bindingRt.smallSquareTextRt.setVisibility(View.GONE);
            } else {
                bindingRt.smallSquareTextRt.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingRt.smallSquareTextRt.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingRt.smallSquareTextRt.setTextColor(getResources().getColor(R.color.white));
                }
                bindingRt.smallSquareTextRt.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingRt.smallSquareImageRt.setVisibility(View.GONE);
                bindingRt.smallSquareTextRt.topDown = isTopToBottom;
                bindingRt.smallCircleTextRt.isCircle = false;
                bindingRt.smallCircleTextRt.isRight = isRight;
            }

            bindingRt.smallSquareContainerRt.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingRt.closeFrameLayoutRt.setVisibility(View.GONE);
                    bindingRt.closeButtonRt.setVisibility(View.GONE);
                    bindingRt.bigContainerRt.setVisibility(View.GONE);
                    bindingRt.arrowSquareRt.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingRt.closeFrameLayoutRt.setVisibility(View.VISIBLE);
                    bindingRt.closeButtonRt.setVisibility(View.VISIBLE);
                    bindingRt.bigContainerRt.setVisibility(View.VISIBLE);
                    bindingRt.arrowSquareRt.setText(getString(R.string.notification_left_arrow));
                }
            });
        }

        if(isMaxiBackgroundImage) {
            Picasso.get().load(mExtendedProps.getMaxiBackgroundImage())
                    .into(bindingRt.bigBackgroundImageRt);
        } else {
            if(mExtendedProps.getMaxiBackgroundColor() != null && !mExtendedProps.getMaxiBackgroundColor().equals("")) {
                bindingRt.bigContainerRt.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMaxiBackgroundColor()));
            } else {
                bindingRt.bigContainerRt.setBackgroundColor(getResources().getColor(R.color.white));
            }
            bindingRt.bigBackgroundImageRt.setVisibility(View.GONE);
        }

        if(mExtendedProps.getMaxiImage() != null && !mExtendedProps.getMaxiImage().equals("")) {
            Picasso.get().load(mExtendedProps.getMaxiImage())
                    .into(bindingRt.bigImageRt);
        }

        bindingRt.bigContainerRt.setOnClickListener(v -> {
            handleBigContainerClick();
        });
    }

    private void adjustRm() {
        bindingRm.smallSquareContainerRm.setVisibility(View.VISIBLE);
        bindingRm.smallCircleContainerRm.setVisibility(View.VISIBLE);
        bindingRm.arrowSquareRm.setVisibility(View.VISIBLE);
        bindingRm.arrowCircleRm.setVisibility(View.VISIBLE);
        bindingRm.smallSquareTextRm.setVisibility(View.VISIBLE);
        bindingRm.smallCircleTextRm.setVisibility(View.VISIBLE);
        bindingRm.smallSquareImageRm.setVisibility(View.VISIBLE);
        bindingRm.smallCircleImageRm.setVisibility(View.VISIBLE);
        bindingRm.smallCircleBackgroundImageRm.setVisibility(View.VISIBLE);
        bindingRm.smallSquareBackgroundImageRm.setVisibility(View.VISIBLE);
        bindingRm.bigContainerRm.setVisibility(View.GONE);
        bindingRm.closeFrameLayoutRm.setVisibility(View.GONE);
        bindingRm.closeButtonRm.setOnClickListener(v -> endFragment());

        switch (shape) {
            case SHARP_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Picasso.get().load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRm.smallSquareBackgroundImageRm);
                    }
                } else {
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        bindingRm.smallSquareContainerRm.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        bindingRm.smallSquareContainerRm.setBackgroundColor(getResources().getColor(R.color.white));
                    }
                    bindingRm.smallSquareBackgroundImageRm.setVisibility(View.GONE);
                }
                bindingRm.smallCircleContainerRm.setVisibility(View.GONE);
                break;
            case SOFT_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(40f, 0f, 0f, 40f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRm.smallSquareBackgroundImageRm);
                    }
                } else {
                    bindingRm.smallSquareContainerRm.setBackgroundResource(R.drawable.rounded_corners_left);
                    bindingRm.smallSquareTextRm.setBackgroundResource(R.drawable.rounded_corners_left);
                    bindingRm.smallSquareImageRm.setBackgroundResource(R.drawable.rounded_corners_left);
                    GradientDrawable gd = (GradientDrawable) bindingRm.smallSquareContainerRm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gd.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gd.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdText = (GradientDrawable) bindingRm.smallSquareTextRm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdImage = (GradientDrawable) bindingRm.smallSquareImageRm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingRm.smallSquareBackgroundImageRm.setVisibility(View.GONE);
                }
                bindingRm.smallCircleContainerRm.setVisibility(View.GONE);
                break;
            case CIRCLE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(500f, 0f, 0f, 500f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRm.smallCircleBackgroundImageRm);
                    }
                } else {
                    bindingRm.smallCircleContainerRm.setBackgroundResource(R.drawable.left_half_circle);
                    bindingRm.smallCircleTextRm.setBackgroundResource(R.drawable.left_half_circle);
                    bindingRm.smallCircleImageRm.setBackgroundResource(R.drawable.left_half_circle);
                    GradientDrawable gdCircle = (GradientDrawable) bindingRm.smallCircleContainerRm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircle.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircle.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleText = (GradientDrawable) bindingRm.smallCircleTextRm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleImage = (GradientDrawable) bindingRm.smallCircleImageRm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingRm.smallCircleBackgroundImageRm.setVisibility(View.GONE);
                }
                bindingRm.smallSquareContainerRm.setVisibility(View.GONE);
                break;
        }

        if(shape == Shape.CIRCLE) {
            if(!isArrow) {
                bindingRm.arrowCircleRm.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingRm.arrowCircleRm.setText(getString(R.string.notification_left_arrow));
            } else {
                bindingRm.arrowCircleRm.setText(getString(R.string.notification_right_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingRm.arrowCircleRm.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingRm.arrowCircleRm.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                Glide.with(getActivity())
                        .asBitmap()
                        .transform(new MultiTransformation(new CenterCrop(),
                                new GranularRoundedCorners(500f, 0f, 0f, 500f)))
                        .load(mExtendedProps.getMiniImage())
                        .into(bindingRm.smallCircleImageRm);
                bindingRm.smallCircleTextRm.setVisibility(View.GONE);
            } else {
                bindingRm.smallCircleTextRm.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingRm.smallCircleTextRm.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingRm.smallCircleTextRm.setTextColor(getResources().getColor(R.color.white));
                }
                bindingRm.smallCircleTextRm.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingRm.smallCircleImageRm.setVisibility(View.GONE);
                bindingRm.smallCircleTextRm.topDown = isTopToBottom;
                bindingRm.smallCircleTextRm.isCircle = true;
                bindingRm.smallCircleTextRm.isRight = isRight;
            }

            bindingRm.smallCircleContainerRm.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingRm.closeFrameLayoutRm.setVisibility(View.GONE);
                    bindingRm.closeButtonRm.setVisibility(View.GONE);
                    bindingRm.bigContainerRm.setVisibility(View.GONE);
                    bindingRm.arrowCircleRm.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingRm.closeFrameLayoutRm.setVisibility(View.VISIBLE);
                    bindingRm.closeButtonRm.setVisibility(View.VISIBLE);
                    bindingRm.bigContainerRm.setVisibility(View.VISIBLE);
                    bindingRm.arrowCircleRm.setText(getString(R.string.notification_left_arrow));
                }
            });
        } else {
            if(!isArrow) {
                bindingRm.arrowSquareRm.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingRm.arrowSquareRm.setText(getString(R.string.notification_left_arrow));
            } else {
                bindingRm.arrowSquareRm.setText(getString(R.string.notification_right_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingRm.arrowSquareRm.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingRm.arrowSquareRm.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                if(shape == Shape.SOFT_EDGE) {
                    Glide.with(getActivity())
                            .asBitmap()
                            .transform(new MultiTransformation(new CenterCrop(),
                                    new GranularRoundedCorners(40f, 0f, 0f, 40f)))
                            .load(mExtendedProps.getMiniImage())
                            .into(bindingRm.smallSquareImageRm);
                } else {
                    Picasso.get().load(mExtendedProps.getMiniImage())
                            .into(bindingRm.smallSquareImageRm);
                }
                bindingRm.smallSquareTextRm.setVisibility(View.GONE);
            } else {
                bindingRm.smallSquareTextRm.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingRm.smallSquareTextRm.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingRm.smallSquareTextRm.setTextColor(getResources().getColor(R.color.white));
                }
                bindingRm.smallSquareTextRm.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingRm.smallSquareImageRm.setVisibility(View.GONE);
                bindingRm.smallSquareTextRm.topDown = isTopToBottom;
                bindingRm.smallCircleTextRm.isCircle = false;
                bindingRm.smallCircleTextRm.isRight = isRight;
            }

            bindingRm.smallSquareContainerRm.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingRm.closeFrameLayoutRm.setVisibility(View.GONE);
                    bindingRm.closeButtonRm.setVisibility(View.GONE);
                    bindingRm.bigContainerRm.setVisibility(View.GONE);
                    bindingRm.arrowSquareRm.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingRm.closeFrameLayoutRm.setVisibility(View.VISIBLE);
                    bindingRm.closeButtonRm.setVisibility(View.VISIBLE);
                    bindingRm.bigContainerRm.setVisibility(View.VISIBLE);
                    bindingRm.arrowSquareRm.setText(getString(R.string.notification_left_arrow));
                }
            });
        }

        if(isMaxiBackgroundImage) {
            Picasso.get().load(mExtendedProps.getMaxiBackgroundImage())
                    .into(bindingRm.bigBackgroundImageRm);
        } else {
            if(mExtendedProps.getMaxiBackgroundColor() != null && !mExtendedProps.getMaxiBackgroundColor().equals("")) {
                bindingRm.bigContainerRm.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMaxiBackgroundColor()));
            } else {
                bindingRm.bigContainerRm.setBackgroundColor(getResources().getColor(R.color.white));
            }
            bindingRm.bigBackgroundImageRm.setVisibility(View.GONE);
        }

        if(mExtendedProps.getMaxiImage() != null && !mExtendedProps.getMaxiImage().equals("")) {
            Picasso.get().load(mExtendedProps.getMaxiImage())
                    .into(bindingRm.bigImageRm);
        }

        bindingRm.bigContainerRm.setOnClickListener(v -> {
            handleBigContainerClick();
        });
    }

    private void adjustRb() {
        bindingRb.smallSquareContainerRb.setVisibility(View.VISIBLE);
        bindingRb.smallCircleContainerRb.setVisibility(View.VISIBLE);
        bindingRb.arrowSquareRb.setVisibility(View.VISIBLE);
        bindingRb.arrowCircleRb.setVisibility(View.VISIBLE);
        bindingRb.smallSquareTextRb.setVisibility(View.VISIBLE);
        bindingRb.smallCircleTextRb.setVisibility(View.VISIBLE);
        bindingRb.smallSquareImageRb.setVisibility(View.VISIBLE);
        bindingRb.smallCircleImageRb.setVisibility(View.VISIBLE);
        bindingRb.smallCircleBackgroundImageRb.setVisibility(View.VISIBLE);
        bindingRb.smallSquareBackgroundImageRb.setVisibility(View.VISIBLE);
        bindingRb.bigContainerRb.setVisibility(View.GONE);
        bindingRb.closeFrameLayoutRb.setVisibility(View.GONE);
        bindingRb.closeButtonRb.setOnClickListener(v -> endFragment());

        switch (shape) {
            case SHARP_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Picasso.get().load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRb.smallSquareBackgroundImageRb);
                    }
                } else {
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        bindingRb.smallSquareContainerRb.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        bindingRb.smallSquareContainerRb.setBackgroundColor(getResources().getColor(R.color.white));
                    }
                    bindingRb.smallSquareBackgroundImageRb.setVisibility(View.GONE);
                }
                bindingRb.smallCircleContainerRb.setVisibility(View.GONE);
                break;
            case SOFT_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(40f, 0f, 0f, 40f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRb.smallSquareBackgroundImageRb);
                    }
                } else {
                    bindingRb.smallSquareContainerRb.setBackgroundResource(R.drawable.rounded_corners_left);
                    bindingRb.smallSquareTextRb.setBackgroundResource(R.drawable.rounded_corners_left);
                    bindingRb.smallSquareImageRb.setBackgroundResource(R.drawable.rounded_corners_left);
                    GradientDrawable gd = (GradientDrawable) bindingRb.smallSquareContainerRb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gd.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gd.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdText = (GradientDrawable) bindingRb.smallSquareTextRb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdImage = (GradientDrawable) bindingRb.smallSquareImageRb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingRb.smallSquareBackgroundImageRb.setVisibility(View.GONE);
                }
                bindingRb.smallCircleContainerRb.setVisibility(View.GONE);
                break;
            case CIRCLE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(500f, 0f, 0f, 500f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingRb.smallCircleBackgroundImageRb);
                    }
                } else {
                    bindingRb.smallCircleContainerRb.setBackgroundResource(R.drawable.left_half_circle);
                    bindingRb.smallCircleTextRb.setBackgroundResource(R.drawable.left_half_circle);
                    bindingRb.smallCircleImageRb.setBackgroundResource(R.drawable.left_half_circle);
                    GradientDrawable gdCircle = (GradientDrawable) bindingRb.smallCircleContainerRb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircle.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircle.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleText = (GradientDrawable) bindingRb.smallCircleTextRb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleImage = (GradientDrawable) bindingRb.smallCircleImageRb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingRb.smallCircleBackgroundImageRb.setVisibility(View.GONE);
                }
                bindingRb.smallSquareContainerRb.setVisibility(View.GONE);
                break;
        }

        if(shape == Shape.CIRCLE) {
            if(!isArrow) {
                bindingRb.arrowCircleRb.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingRb.arrowCircleRb.setText(getString(R.string.notification_left_arrow));
            } else {
                bindingRb.arrowCircleRb.setText(getString(R.string.notification_right_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingRb.arrowCircleRb.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingRb.arrowCircleRb.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                Glide.with(getActivity())
                        .asBitmap()
                        .transform(new MultiTransformation(new CenterCrop(),
                                new GranularRoundedCorners(500f, 0f, 0f, 500f)))
                        .load(mExtendedProps.getMiniImage())
                        .into(bindingRb.smallCircleImageRb);
                bindingRb.smallCircleTextRb.setVisibility(View.GONE);
            } else {
                bindingRb.smallCircleTextRb.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingRb.smallCircleTextRb.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingRb.smallCircleTextRb.setTextColor(getResources().getColor(R.color.white));
                }
                bindingRb.smallCircleTextRb.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingRb.smallCircleImageRb.setVisibility(View.GONE);
                bindingRb.smallCircleTextRb.topDown = isTopToBottom;
                bindingRb.smallCircleTextRb.isCircle = true;
                bindingRb.smallCircleTextRb.isRight = isRight;
            }

            bindingRb.smallCircleContainerRb.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingRb.closeFrameLayoutRb.setVisibility(View.GONE);
                    bindingRb.closeButtonRb.setVisibility(View.GONE);
                    bindingRb.bigContainerRb.setVisibility(View.GONE);
                    bindingRb.arrowCircleRb.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingRb.closeFrameLayoutRb.setVisibility(View.VISIBLE);
                    bindingRb.closeButtonRb.setVisibility(View.VISIBLE);
                    bindingRb.bigContainerRb.setVisibility(View.VISIBLE);
                    bindingRb.arrowCircleRb.setText(getString(R.string.notification_left_arrow));
                }
            });
        } else {
            if(!isArrow) {
                bindingRb.arrowSquareRb.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingRb.arrowSquareRb.setText(getString(R.string.notification_left_arrow));
            } else {
                bindingRb.arrowSquareRb.setText(getString(R.string.notification_right_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingRb.arrowSquareRb.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingRb.arrowSquareRb.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                if(shape == Shape.SOFT_EDGE) {
                    Glide.with(getActivity())
                            .asBitmap()
                            .transform(new MultiTransformation(new CenterCrop(),
                                    new GranularRoundedCorners(40f, 0f, 0f, 40f)))
                            .load(mExtendedProps.getMiniImage())
                            .into(bindingRb.smallSquareImageRb);
                } else {
                    Picasso.get().load(mExtendedProps.getMiniImage())
                            .into(bindingRb.smallSquareImageRb);
                }
                bindingRb.smallSquareTextRb.setVisibility(View.GONE);
            } else {
                bindingRb.smallSquareTextRb.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingRb.smallSquareTextRb.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingRb.smallSquareTextRb.setTextColor(getResources().getColor(R.color.white));
                }
                bindingRb.smallSquareTextRb.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingRb.smallSquareImageRb.setVisibility(View.GONE);
                bindingRb.smallSquareTextRb.topDown = isTopToBottom;
                bindingRb.smallCircleTextRb.isCircle = false;
                bindingRb.smallCircleTextRb.isRight = isRight;
            }

            bindingRb.smallSquareContainerRb.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingRb.closeFrameLayoutRb.setVisibility(View.GONE);
                    bindingRb.closeButtonRb.setVisibility(View.GONE);
                    bindingRb.bigContainerRb.setVisibility(View.GONE);
                    bindingRb.arrowCircleRb.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingRb.closeFrameLayoutRb.setVisibility(View.VISIBLE);
                    bindingRb.closeButtonRb.setVisibility(View.VISIBLE);
                    bindingRb.bigContainerRb.setVisibility(View.VISIBLE);
                    bindingRb.arrowCircleRb.setText(getString(R.string.notification_left_arrow));
                }
            });
        }

        if(isMaxiBackgroundImage) {
            Picasso.get().load(mExtendedProps.getMaxiBackgroundImage())
                    .into(bindingRb.bigBackgroundImageRb);
        } else {
            if(mExtendedProps.getMaxiBackgroundColor() != null && !mExtendedProps.getMaxiBackgroundColor().equals("")) {
                bindingRb.bigContainerRb.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMaxiBackgroundColor()));
            } else {
                bindingRb.bigContainerRb.setBackgroundColor(getResources().getColor(R.color.white));
            }
            bindingRb.bigBackgroundImageRb.setVisibility(View.GONE);
        }

        if(mExtendedProps.getMaxiImage() != null && !mExtendedProps.getMaxiImage().equals("")) {
            Picasso.get().load(mExtendedProps.getMaxiImage())
                    .into(bindingRb.bigImageRb);
        }

        bindingRb.bigContainerRb.setOnClickListener(v -> {
            handleBigContainerClick();
        });
    }

    private void adjustLt() {
        bindingLt.smallSquareContainerLt.setVisibility(View.VISIBLE);
        bindingLt.smallCircleContainerLt.setVisibility(View.VISIBLE);
        bindingLt.arrowSquareLt.setVisibility(View.VISIBLE);
        bindingLt.arrowCircleLt.setVisibility(View.VISIBLE);
        bindingLt.smallSquareTextLt.setVisibility(View.VISIBLE);
        bindingLt.smallCircleTextLt.setVisibility(View.VISIBLE);
        bindingLt.smallSquareImageLt.setVisibility(View.VISIBLE);
        bindingLt.smallCircleImageLt.setVisibility(View.VISIBLE);
        bindingLt.smallCircleBackgroundImageLt.setVisibility(View.VISIBLE);
        bindingLt.smallSquareBackgroundImageLt.setVisibility(View.VISIBLE);
        bindingLt.bigContainerLt.setVisibility(View.GONE);
        bindingLt.closeFrameLayoutLt.setVisibility(View.GONE);
        bindingLt.closeButtonLt.setOnClickListener(v -> endFragment());

        switch (shape) {
            case SHARP_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Picasso.get().load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLt.smallSquareBackgroundImageLt);
                    }
                } else {
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        bindingLt.smallSquareContainerLt.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        bindingLt.smallSquareContainerLt.setBackgroundColor(getResources().getColor(R.color.white));
                    }
                    bindingLt.smallSquareBackgroundImageLt.setVisibility(View.GONE);
                }
                bindingLt.smallCircleContainerLt.setVisibility(View.GONE);
                break;
            case SOFT_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(0f, 40f, 40f, 0f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLt.smallSquareBackgroundImageLt);
                    }
                } else {
                    bindingLt.smallSquareContainerLt.setBackgroundResource(R.drawable.rounded_corners_right);
                    bindingLt.smallSquareTextLt.setBackgroundResource(R.drawable.rounded_corners_right);
                    bindingLt.smallSquareImageLt.setBackgroundResource(R.drawable.rounded_corners_right);
                    GradientDrawable gd = (GradientDrawable) bindingLt.smallSquareContainerLt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gd.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gd.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdText = (GradientDrawable) bindingLt.smallSquareTextLt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdImage = (GradientDrawable) bindingLt.smallSquareImageLt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingLt.smallSquareBackgroundImageLt.setVisibility(View.GONE);
                }
                bindingLt.smallCircleContainerLt.setVisibility(View.GONE);
                break;
            case CIRCLE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(0f, 500f, 500f, 0f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLt.smallCircleBackgroundImageLt);
                    }
                } else {
                    bindingLt.smallCircleContainerLt.setBackgroundResource(R.drawable.right_half_circle);
                    bindingLt.smallCircleTextLt.setBackgroundResource(R.drawable.right_half_circle);
                    bindingLt.smallCircleImageLt.setBackgroundResource(R.drawable.right_half_circle);
                    GradientDrawable gdCircle = (GradientDrawable) bindingLt.smallCircleContainerLt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircle.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircle.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleText = (GradientDrawable) bindingLt.smallCircleTextLt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleImage = (GradientDrawable) bindingLt.smallCircleImageLt.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingLt.smallCircleBackgroundImageLt.setVisibility(View.GONE);
                }
                bindingLt.smallSquareContainerLt.setVisibility(View.GONE);
                break;
        }

        if(shape == Shape.CIRCLE) {
            if(!isArrow) {
                bindingLt.arrowCircleLt.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingLt.arrowCircleLt.setText(getString(R.string.notification_right_arrow));
            } else {
                bindingLt.arrowCircleLt.setText(getString(R.string.notification_left_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingLt.arrowCircleLt.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingLt.arrowCircleLt.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                Glide.with(getActivity())
                        .asBitmap()
                        .transform(new MultiTransformation(new CenterCrop(),
                                new GranularRoundedCorners(0f, 500f, 500f, 0f)))
                        .load(mExtendedProps.getMiniImage())
                        .into(bindingLt.smallCircleImageLt);
                bindingLt.smallCircleTextLt.setVisibility(View.GONE);
            } else {
                bindingLt.smallCircleTextLt.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingLt.smallCircleTextLt.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingLt.smallCircleTextLt.setTextColor(getResources().getColor(R.color.white));
                }
                bindingLt.smallCircleTextLt.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingLt.smallCircleImageLt.setVisibility(View.GONE);
                bindingLt.smallCircleTextLt.topDown = isTopToBottom;
                bindingLt.smallCircleTextLt.isCircle = true;
                bindingLt.smallCircleTextLt.isRight = isRight;
            }

            bindingLt.smallCircleContainerLt.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingLt.closeFrameLayoutLt.setVisibility(View.GONE);
                    bindingLt.closeButtonLt.setVisibility(View.GONE);
                    bindingLt.bigContainerLt.setVisibility(View.GONE);
                    bindingLt.arrowCircleLt.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingLt.closeFrameLayoutLt.setVisibility(View.VISIBLE);
                    bindingLt.closeButtonLt.setVisibility(View.VISIBLE);
                    bindingLt.bigContainerLt.setVisibility(View.VISIBLE);
                    bindingLt.arrowCircleLt.setText(getString(R.string.notification_left_arrow));
                }
            });
        } else {
            if(!isArrow) {
                bindingLt.arrowSquareLt.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingLt.arrowSquareLt.setText(getString(R.string.notification_right_arrow));
            } else {
                bindingLt.arrowSquareLt.setText(getString(R.string.notification_left_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingLt.arrowSquareLt.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingLt.arrowSquareLt.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                if(shape == Shape.SOFT_EDGE) {
                    Glide.with(getActivity())
                            .asBitmap()
                            .transform(new MultiTransformation(new CenterCrop(),
                                    new GranularRoundedCorners(0f, 40f, 40f, 0f)))
                            .load(mExtendedProps.getMiniImage())
                            .into(bindingLt.smallSquareImageLt);
                } else {
                    Picasso.get().load(mExtendedProps.getMiniImage())
                            .into(bindingLt.smallSquareImageLt);
                }
                bindingLt.smallSquareTextLt.setVisibility(View.GONE);
            } else {
                bindingLt.smallSquareTextLt.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingLt.smallSquareTextLt.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingLt.smallSquareTextLt.setTextColor(getResources().getColor(R.color.white));
                }
                bindingLt.smallSquareTextLt.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingLt.smallSquareImageLt.setVisibility(View.GONE);
                bindingLt.smallSquareTextLt.topDown = isTopToBottom;
                bindingLt.smallCircleTextLt.isCircle = false;
                bindingLt.smallCircleTextLt.isRight = isRight;
            }

            bindingLt.smallSquareContainerLt.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingLt.closeFrameLayoutLt.setVisibility(View.GONE);
                    bindingLt.closeButtonLt.setVisibility(View.GONE);
                    bindingLt.bigContainerLt.setVisibility(View.GONE);
                    bindingLt.arrowCircleLt.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingLt.closeFrameLayoutLt.setVisibility(View.VISIBLE);
                    bindingLt.closeButtonLt.setVisibility(View.VISIBLE);
                    bindingLt.bigContainerLt.setVisibility(View.VISIBLE);
                    bindingLt.arrowCircleLt.setText(getString(R.string.notification_left_arrow));
                }
            });
        }

        if(isMaxiBackgroundImage) {
            Picasso.get().load(mExtendedProps.getMaxiBackgroundImage())
                    .into(bindingLt.bigBackgroundImageLt);
        } else {
            if(mExtendedProps.getMaxiBackgroundColor() != null && !mExtendedProps.getMaxiBackgroundColor().equals("")) {
                bindingLt.bigContainerLt.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMaxiBackgroundColor()));
            } else {
                bindingLt.bigContainerLt.setBackgroundColor(getResources().getColor(R.color.white));
            }
            bindingLt.bigBackgroundImageLt.setVisibility(View.GONE);
        }

        if(mExtendedProps.getMaxiImage() != null && !mExtendedProps.getMaxiImage().equals("")) {
            Picasso.get().load(mExtendedProps.getMaxiImage())
                    .into(bindingLt.bigImageLt);
        }

        bindingLt.bigContainerLt.setOnClickListener(v -> {
            handleBigContainerClick();
        });
    }

    private void adjustLm() {
        bindingLm.smallSquareContainerLm.setVisibility(View.VISIBLE);
        bindingLm.smallCircleContainerLm.setVisibility(View.VISIBLE);
        bindingLm.arrowSquareLm.setVisibility(View.VISIBLE);
        bindingLm.arrowCircleLm.setVisibility(View.VISIBLE);
        bindingLm.smallSquareTextLm.setVisibility(View.VISIBLE);
        bindingLm.smallCircleTextLm.setVisibility(View.VISIBLE);
        bindingLm.smallSquareImageLm.setVisibility(View.VISIBLE);
        bindingLm.smallCircleImageLm.setVisibility(View.VISIBLE);
        bindingLm.smallCircleBackgroundImageLm.setVisibility(View.VISIBLE);
        bindingLm.smallSquareBackgroundImageLm.setVisibility(View.VISIBLE);
        bindingLm.bigContainerLm.setVisibility(View.GONE);
        bindingLm.closeFrameLayoutLm.setVisibility(View.GONE);
        bindingLm.closeButtonLm.setOnClickListener(v -> endFragment());

        switch (shape) {
            case SHARP_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Picasso.get().load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLm.smallSquareBackgroundImageLm);
                    }
                } else {
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        bindingLm.smallSquareContainerLm.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        bindingLm.smallSquareContainerLm.setBackgroundColor(getResources().getColor(R.color.white));
                    }
                    bindingLm.smallSquareBackgroundImageLm.setVisibility(View.GONE);
                }
                bindingLm.smallCircleContainerLm.setVisibility(View.GONE);
                break;
            case SOFT_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(0f, 40f, 40f, 0f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLm.smallSquareBackgroundImageLm);
                    }
                } else {
                    bindingLm.smallSquareContainerLm.setBackgroundResource(R.drawable.rounded_corners_right);
                    bindingLm.smallSquareTextLm.setBackgroundResource(R.drawable.rounded_corners_right);
                    bindingLm.smallSquareImageLm.setBackgroundResource(R.drawable.rounded_corners_right);
                    GradientDrawable gd = (GradientDrawable) bindingLm.smallSquareContainerLm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gd.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gd.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdText = (GradientDrawable) bindingLm.smallSquareTextLm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdImage = (GradientDrawable) bindingLm.smallSquareImageLm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingLm.smallSquareBackgroundImageLm.setVisibility(View.GONE);
                }
                bindingLm.smallCircleContainerLm.setVisibility(View.GONE);
                break;
            case CIRCLE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(0f, 500f, 500f, 0f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLm.smallCircleBackgroundImageLm);
                    }
                } else {
                    bindingLm.smallCircleContainerLm.setBackgroundResource(R.drawable.right_half_circle);
                    bindingLm.smallCircleTextLm.setBackgroundResource(R.drawable.right_half_circle);
                    bindingLm.smallCircleImageLm.setBackgroundResource(R.drawable.right_half_circle);
                    GradientDrawable gdCircle = (GradientDrawable) bindingLm.smallCircleContainerLm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircle.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircle.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleText = (GradientDrawable) bindingLm.smallCircleTextLm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleImage = (GradientDrawable) bindingLm.smallCircleImageLm.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingLm.smallCircleBackgroundImageLm.setVisibility(View.GONE);
                }
                bindingLm.smallSquareContainerLm.setVisibility(View.GONE);
                break;
        }

        if(shape == Shape.CIRCLE) {
            if(!isArrow) {
                bindingLm.arrowCircleLm.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingLm.arrowCircleLm.setText(getString(R.string.notification_right_arrow));
            } else {
                bindingLm.arrowCircleLm.setText(getString(R.string.notification_left_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingLm.arrowCircleLm.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingLm.arrowCircleLm.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                Glide.with(getActivity())
                        .asBitmap()
                        .transform(new MultiTransformation(new CenterCrop(),
                                new GranularRoundedCorners(0f, 500f, 500f, 0f)))
                        .load(mExtendedProps.getMiniImage())
                        .into(bindingLm.smallCircleImageLm);
                bindingLm.smallCircleTextLm.setVisibility(View.GONE);
            } else {
                bindingLm.smallCircleTextLm.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingLm.smallCircleTextLm.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingLm.smallCircleTextLm.setTextColor(getResources().getColor(R.color.white));
                }
                bindingLm.smallCircleTextLm.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingLm.smallCircleImageLm.setVisibility(View.GONE);
                bindingLm.smallCircleTextLm.topDown = isTopToBottom;
                bindingLm.smallCircleTextLm.isCircle = true;
                bindingLm.smallCircleTextLm.isRight = isRight;
            }

            bindingLm.smallCircleContainerLm.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingLm.closeFrameLayoutLm.setVisibility(View.GONE);
                    bindingLm.closeButtonLm.setVisibility(View.GONE);
                    bindingLm.bigContainerLm.setVisibility(View.GONE);
                    bindingLm.arrowCircleLm.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingLm.closeFrameLayoutLm.setVisibility(View.VISIBLE);
                    bindingLm.closeButtonLm.setVisibility(View.VISIBLE);
                    bindingLm.bigContainerLm.setVisibility(View.VISIBLE);
                    bindingLm.arrowCircleLm.setText(getString(R.string.notification_left_arrow));
                }
            });
        } else {
            if(!isArrow) {
                bindingLm.arrowSquareLm.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingLm.arrowSquareLm.setText(getString(R.string.notification_right_arrow));
            } else {
                bindingLm.arrowSquareLm.setText(getString(R.string.notification_left_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingLm.arrowSquareLm.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingLm.arrowSquareLm.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                if(shape == Shape.SOFT_EDGE) {
                    Glide.with(getActivity())
                            .asBitmap()
                            .transform(new MultiTransformation(new CenterCrop(),
                                    new GranularRoundedCorners(0f, 40f, 40f, 0f)))
                            .load(mExtendedProps.getMiniImage())
                            .into(bindingLm.smallSquareImageLm);
                } else {
                    Picasso.get().load(mExtendedProps.getMiniImage())
                            .into(bindingLm.smallSquareImageLm);
                }
                bindingLm.smallSquareTextLm.setVisibility(View.GONE);
            } else {
                bindingLm.smallSquareTextLm.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingLm.smallSquareTextLm.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingLm.smallSquareTextLm.setTextColor(getResources().getColor(R.color.white));
                }
                bindingLm.smallSquareTextLm.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingLm.smallSquareImageLm.setVisibility(View.GONE);
                bindingLm.smallSquareTextLm.topDown = isTopToBottom;
                bindingLm.smallCircleTextLm.isCircle = false;
                bindingLm.smallCircleTextLm.isRight = isRight;
            }

            bindingLm.smallSquareContainerLm.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingLm.closeFrameLayoutLm.setVisibility(View.GONE);
                    bindingLm.closeButtonLm.setVisibility(View.GONE);
                    bindingLm.bigContainerLm.setVisibility(View.GONE);
                    bindingLm.arrowCircleLm.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingLm.closeFrameLayoutLm.setVisibility(View.VISIBLE);
                    bindingLm.closeButtonLm.setVisibility(View.VISIBLE);
                    bindingLm.bigContainerLm.setVisibility(View.VISIBLE);
                    bindingLm.arrowCircleLm.setText(getString(R.string.notification_left_arrow));
                }
            });
        }

        if(isMaxiBackgroundImage) {
            Picasso.get().load(mExtendedProps.getMaxiBackgroundImage())
                    .into(bindingLm.bigBackgroundImageLm);
        } else {
            if(mExtendedProps.getMaxiBackgroundColor() != null && !mExtendedProps.getMaxiBackgroundColor().equals("")) {
                bindingLm.bigContainerLm.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMaxiBackgroundColor()));
            } else {
                bindingLm.bigContainerLm.setBackgroundColor(getResources().getColor(R.color.white));
            }
            bindingLm.bigBackgroundImageLm.setVisibility(View.GONE);
        }

        if(mExtendedProps.getMaxiImage() != null && !mExtendedProps.getMaxiImage().equals("")) {
            Picasso.get().load(mExtendedProps.getMaxiImage())
                    .into(bindingLm.bigImageLm);
        }

        bindingLm.bigContainerLm.setOnClickListener(v -> {
            handleBigContainerClick();
        });
    }

    private void adjustLb() {
        bindingLb.smallSquareContainerLb.setVisibility(View.VISIBLE);
        bindingLb.smallCircleContainerLb.setVisibility(View.VISIBLE);
        bindingLb.arrowSquareLb.setVisibility(View.VISIBLE);
        bindingLb.arrowCircleLb.setVisibility(View.VISIBLE);
        bindingLb.smallSquareTextLb.setVisibility(View.VISIBLE);
        bindingLb.smallCircleTextLb.setVisibility(View.VISIBLE);
        bindingLb.smallSquareImageLb.setVisibility(View.VISIBLE);
        bindingLb.smallCircleImageLb.setVisibility(View.VISIBLE);
        bindingLb.smallCircleBackgroundImageLb.setVisibility(View.VISIBLE);
        bindingLb.smallSquareBackgroundImageLb.setVisibility(View.VISIBLE);
        bindingLb.bigContainerLb.setVisibility(View.GONE);
        bindingLb.closeFrameLayoutLb.setVisibility(View.GONE);
        bindingLb.closeButtonLb.setOnClickListener(v -> endFragment());

        switch (shape) {
            case SHARP_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Picasso.get().load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLb.smallSquareBackgroundImageLb);
                    }
                } else {
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        bindingLb.smallSquareContainerLb.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        bindingLb.smallSquareContainerLb.setBackgroundColor(getResources().getColor(R.color.white));
                    }
                    bindingLb.smallSquareBackgroundImageLb.setVisibility(View.GONE);
                }
                bindingLb.smallCircleContainerLb.setVisibility(View.GONE);
                break;
            case SOFT_EDGE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(0f, 40f, 40f, 0f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLb.smallSquareBackgroundImageLb);
                    }
                } else {
                    bindingLb.smallSquareContainerLb.setBackgroundResource(R.drawable.rounded_corners_right);
                    bindingLb.smallSquareTextLb.setBackgroundResource(R.drawable.rounded_corners_right);
                    bindingLb.smallSquareImageLb.setBackgroundResource(R.drawable.rounded_corners_right);
                    GradientDrawable gd = (GradientDrawable) bindingLb.smallSquareContainerLb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gd.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gd.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdText = (GradientDrawable) bindingLb.smallSquareTextLb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdImage = (GradientDrawable) bindingLb.smallSquareImageLb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingLb.smallSquareBackgroundImageLb.setVisibility(View.GONE);
                }
                bindingLb.smallCircleContainerLb.setVisibility(View.GONE);
                break;
            case CIRCLE:
                if(isMiniBackgroundImage) {
                    if(!isSmallImage) {
                        Glide.with(getActivity())
                                .asBitmap()
                                .transform(new MultiTransformation(new CenterCrop(),
                                        new GranularRoundedCorners(0f, 500f, 500f, 0f)))
                                .load(mExtendedProps.getMiniBackgroundImage())
                                .into(bindingLb.smallCircleBackgroundImageLb);
                    }
                } else {
                    bindingLb.smallCircleContainerLb.setBackgroundResource(R.drawable.right_half_circle);
                    bindingLb.smallCircleTextLb.setBackgroundResource(R.drawable.right_half_circle);
                    bindingLb.smallCircleImageLb.setBackgroundResource(R.drawable.right_half_circle);
                    GradientDrawable gdCircle = (GradientDrawable) bindingLb.smallCircleContainerLb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircle.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircle.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleText = (GradientDrawable) bindingLb.smallCircleTextLb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleText.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleText.setColor(getResources().getColor(R.color.white));
                    }
                    GradientDrawable gdCircleImage = (GradientDrawable) bindingLb.smallCircleImageLb.getBackground();
                    if(mExtendedProps.getMiniBackgroundColor() != null && !mExtendedProps.getMiniBackgroundColor().equals("")) {
                        gdCircleImage.setColor(parseColorOrWhite(mExtendedProps.getMiniBackgroundColor()));
                    } else {
                        gdCircleImage.setColor(getResources().getColor(R.color.white));
                    }
                    bindingLb.smallCircleBackgroundImageLb.setVisibility(View.GONE);
                }
                bindingLb.smallSquareContainerLb.setVisibility(View.GONE);
                break;
        }

        if(shape == Shape.CIRCLE) {
            if(!isArrow) {
                bindingLb.arrowCircleLb.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingLb.arrowCircleLb.setText(getString(R.string.notification_right_arrow));
            } else {
                bindingLb.arrowCircleLb.setText(getString(R.string.notification_left_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingLb.arrowCircleLb.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingLb.arrowCircleLb.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                Glide.with(getActivity())
                        .asBitmap()
                        .transform(new MultiTransformation(new CenterCrop(),
                                new GranularRoundedCorners(0f, 500f, 500f, 0f)))
                        .load(mExtendedProps.getMiniImage())
                        .into(bindingLb.smallCircleImageLb);
                bindingLb.smallCircleTextLb.setVisibility(View.GONE);
            } else {
                bindingLb.smallCircleTextLb.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingLb.smallCircleTextLb.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingLb.smallCircleTextLb.setTextColor(getResources().getColor(R.color.white));
                }
                bindingLb.smallCircleTextLb.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingLb.smallCircleImageLb.setVisibility(View.GONE);
                bindingLb.smallCircleTextLb.topDown = isTopToBottom;
                bindingLb.smallCircleTextLb.isCircle = true;
                bindingLb.smallCircleTextLb.isRight = isRight;
            }

            bindingLb.smallCircleContainerLb.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingLb.closeFrameLayoutLb.setVisibility(View.GONE);
                    bindingLb.closeButtonLb.setVisibility(View.GONE);
                    bindingLb.bigContainerLb.setVisibility(View.GONE);
                    bindingLb.arrowCircleLb.setText(getString(R.string.notification_right_arrow));
                } else {
                    isExpanded = true;
                    bindingLb.closeFrameLayoutLb.setVisibility(View.VISIBLE);
                    bindingLb.closeButtonLb.setVisibility(View.VISIBLE);
                    bindingLb.bigContainerLb.setVisibility(View.VISIBLE);
                    bindingLb.arrowCircleLb.setText(getString(R.string.notification_left_arrow));
                }
            });
        } else {
            if(!isArrow) {
                bindingLb.arrowSquareLb.setVisibility(View.GONE);
            }
            if(isExpanded) {
                bindingLb.arrowSquareLb.setText(getString(R.string.notification_right_arrow));
            } else {
                bindingLb.arrowSquareLb.setText(getString(R.string.notification_left_arrow));
            }

            if(mExtendedProps.getArrowColor() != null && !mExtendedProps.getArrowColor().equals("")) {
                bindingLb.arrowSquareLb.setTextColor(parseColorOrWhite(mExtendedProps.getArrowColor()));
            } else {
                bindingLb.arrowSquareLb.setTextColor(getResources().getColor(R.color.white));
            }

            if(isSmallImage) {
                if(shape == Shape.SOFT_EDGE) {
                    Glide.with(getActivity())
                            .asBitmap()
                            .transform(new MultiTransformation(new CenterCrop(),
                                    new GranularRoundedCorners(0f, 40f, 40f, 0f)))
                            .load(mExtendedProps.getMiniImage())
                            .into(bindingLb.smallSquareImageLb);
                } else {
                    Picasso.get().load(mExtendedProps.getMiniImage())
                            .into(bindingLb.smallSquareImageLb);
                }
                bindingLb.smallSquareTextLb.setVisibility(View.GONE);
            } else {
                bindingLb.smallSquareTextLb.setText(mExtendedProps.getMiniText());
                if(mExtendedProps.getMiniTextColor() != null && !mExtendedProps.getMiniTextColor().equals("")) {
                    bindingLb.smallSquareTextLb.setTextColor(parseColorOrWhite(mExtendedProps.getMiniTextColor()));
                } else {
                    bindingLb.smallSquareTextLb.setTextColor(getResources().getColor(R.color.white));
                }
                bindingLb.smallSquareTextLb.setTypeface(mExtendedProps.getMiniFontFamily(getActivity()));
                bindingLb.smallSquareImageLb.setVisibility(View.GONE);
                bindingLb.smallSquareTextLb.topDown = isTopToBottom;
                bindingLb.smallCircleTextLb.isCircle = false;
                bindingLb.smallCircleTextLb.isRight = isRight;
            }

            bindingLb.smallSquareContainerLb.setOnClickListener(v -> {
                if(isExpanded) {
                    isExpanded = false;
                    bindingLb.closeFrameLayoutLb.setVisibility(View.GONE);
                    bindingLb.closeButtonLb.setVisibility(View.GONE);
                    bindingLb.bigContainerLb.setVisibility(View.GONE);
                    bindingLb.arrowSquareLb.setText(getString(R.string.notification_left_arrow));
                } else {
                    isExpanded = true;
                    bindingLb.closeFrameLayoutLb.setVisibility(View.VISIBLE);
                    bindingLb.closeButtonLb.setVisibility(View.VISIBLE);
                    bindingLb.bigContainerLb.setVisibility(View.VISIBLE);
                    bindingLb.arrowSquareLb.setText(getString(R.string.notification_right_arrow));
                }
            });
        }

        if(isMaxiBackgroundImage) {
            Picasso.get().load(mExtendedProps.getMaxiBackgroundImage())
                    .into(bindingLb.bigBackgroundImageLb);
        } else {
            if(mExtendedProps.getMaxiBackgroundColor() != null && !mExtendedProps.getMaxiBackgroundColor().equals("")) {
                bindingLb.bigContainerLb.setBackgroundColor(parseColorOrWhite(mExtendedProps.getMaxiBackgroundColor()));
            } else {
                bindingLb.bigContainerLb.setBackgroundColor(getResources().getColor(R.color.white));
            }
            bindingLb.bigBackgroundImageLb.setVisibility(View.GONE);
        }

        if(mExtendedProps.getMaxiImage() != null && !mExtendedProps.getMaxiImage().equals("")) {
            Picasso.get().load(mExtendedProps.getMaxiImage())
                    .into(bindingLb.bigImageLb);
        }

        bindingLb.bigContainerLb.setOnClickListener(v -> {
            handleBigContainerClick();
        });
    }

    private ButtonFunction getButtonFunctionFromString(@Nullable String functionName) {
        // Kotlin'in ?.lowercase() operatörü, functionName null ise null döner.
        // Java'da bunu açık bir null kontrolü ile yapmalıyız.
        if (functionName == null) {
            // Eğer gelen string null ise varsayılan değeri döndür.
            return ButtonFunction.COPY_REDIRECT;
        }

        // Locale.ROOT olmadan Türkçe yerelde "I" harfi noktasız "ı" olur ve eşleşme bozulur.
        switch (functionName.toLowerCase(Locale.ROOT)) {
            case "copy":
                return ButtonFunction.COPY;
            case "redirect":
                return ButtonFunction.REDIRECT;
            default:
                // 'else' bloğu, 'default' case'ine karşılık gelir.
                return ButtonFunction.COPY_REDIRECT;
        }
    }

    private void copyStaticCodeToClipboard(@Nullable String staticCode) {

        if (staticCode == null || staticCode.isEmpty()) {
            return;
        }

        if (getContext() == null) {
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);

        if (clipboard == null) {
            return;
        }

        ClipData clip = com.visilabs.util.ClipboardUtils.newSensitivePlainText("staticCode", staticCode);

        clipboard.setPrimaryClip(clip);

        Toast.makeText(getContext(), "Kod kopyalandı!", Toast.LENGTH_SHORT).show();
    }

    private void handleBigContainerClick() {
        if (response.getActionData().getReport() != null) {
            Report report = new Report();
            report.click = response.getActionData().getReport().getClick();
            Visilabs.CallAPI().trackActionClick(report);
        }

        switch (buttonFunction) {
            case COPY:
                copyStaticCodeToClipboard(staticCode);
                break;
            case REDIRECT:
                performRedirect();
                break;
            case COPY_REDIRECT:
                copyStaticCodeToClipboard(staticCode);
                performRedirect();
                break;
        }
    }

    private void performRedirect() {
        // The link belongs to the item that is currently shown.
        final String uriString = mExtendedProps.getAndroidLnk();

        // A registered callback takes over the navigation, so that the app can route deep
        // links itself. Opening the link here as well would navigate twice.
        DrawerClickCallback drawerCallback = Visilabs.CallAPI().getDrawerClickCallback();
        if (drawerCallback != null) {
            drawerCallback.onDrawerClick(uriString, currentItemIndex, staticCode);
            return;
        }

        if (uriString != null && uriString.length() > 0) {
            Uri uri;
            try {
                uri = Uri.parse(uriString);
                Intent viewIntent = new Intent(Intent.ACTION_VIEW, uri);
                getActivity().startActivity(viewIntent);
            } catch (Exception e) {
                Log.i(LOG_TAG, "Can't parse notification URI, will not take any action", e);
            }
        }
    }



    @Override
    public void onStop() {
        super.onStop();
        if (getActivity() != null && !getActivity().isChangingConfigurations()) {
            endFragment();
        }
    }

    @Override
    public void onDestroyView() {
        stopAutoScroll();
        minimizedDots = null;
        maximizedDots = null;
        super.onDestroyView();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable("drawer", response);
    }

    private int parseColorOrWhite(String color) {
        return InAppSafeUtils.parseColor(color, getResources().getColor(R.color.white));
    }

    private void endFragment() {
        DrawerActive.setDrawerActive(false);
        DrawerViewActive.setDrawerViewActive(false);
        if (isAdded() && getParentFragmentManager() != null) {
            getParentFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
        } else if (getActivity() != null && getActivity() instanceof FragmentActivity) {
            ((FragmentActivity) getActivity()).getSupportFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
        }
    }
}
