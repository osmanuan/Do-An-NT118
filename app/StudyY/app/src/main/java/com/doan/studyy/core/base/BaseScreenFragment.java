package com.doan.studyy.core.base;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.core.navigation.ScreenRegistry;
import com.doan.studyy.core.utils.ViewAnimationUtils;

import java.util.HashMap;
import java.util.Map;

//The special superclass serves the mechanism to automatically load layout
//according to screenId and automatically save/restore input form state
//(native_screen_state).

public class BaseScreenFragment extends Fragment {

    private final Map<Integer, Integer> layoutMap = new HashMap<>();
    protected ScreenRegistry.spec screenSpec;

    public BaseScreenFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        NavController navController = NavHostFragment.findNavController(this);
        int currentDestId = navController.getCurrentDestination().getId();

        String destName = getResources().getResourceEntryName(currentDestId);
        screenSpec = ScreenRegistry.get(destName);
        
        if (screenSpec != null && screenSpec.layout != null) {
            @SuppressLint("DiscouragedApi")
            int layoutId = getResources().getIdentifier(
                    screenSpec.layout, 
                    "layout", 
                    requireContext().getPackageName()
            );

            if (layoutId != 0) {
                return inflater.inflate(layoutId, container, false);
            }
        }
        if (screenSpec == null) {
            throw new IllegalArgumentException(
                    "Screen spec not found for destination: " + destName
            );
        }
        throw new IllegalArgumentException(
                screenSpec.layout + " NOT FOUND"
        );
    }

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        NavController controller = NavHostFragment.findNavController(this);
        String pkg = requireContext().getPackageName();

        //handle if the button back is touched
        View btnBack = view.findViewById(R.id.btn_back);
        if (btnBack != null) {
            ViewAnimationUtils.applyTouchScaleEffect(btnBack);
            btnBack.setOnClickListener(v -> controller.popBackStack());
        }

        //handle click on navigate to other screens
        View.OnClickListener listener = v -> {
            Integer destID = layoutMap.get(v.getId());
            if (destID != null && destID != 0) {
                // Khong dung controller.navigate(destID) truc tiep: route trong
                // screen_registry.json co the tro sang nested graph khac
                // (home_nav -> studyout_nav / statistics_nav), va navigate(resId)
                // khong tim thay dich den o graph anh em — se crash.
                NavRoutes.navigate(controller, destID);
            }
        };

        //add the routes to Map
        if (screenSpec != null && screenSpec.routes != null) {
            for (ScreenRegistry.route i : screenSpec.routes) {
                if (!i.action.equals("navigate"))
                    continue;
                @SuppressLint("DiscouragedApi")
                Integer btnID = getResources().getIdentifier(i.view, "id", pkg);
                @SuppressLint("DiscouragedApi")
                Integer destID = getResources().getIdentifier(i.target, "id", pkg);

                View btn = view.findViewById(btnID);
                if (btn != null && destID != 0) {
                    layoutMap.put(btnID, destID);
                    ViewAnimationUtils.applyTouchScaleEffect(btn);
                    btn.setOnClickListener(listener);
                }
            }
        }
    }
}